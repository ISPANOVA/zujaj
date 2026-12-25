import UIKit
import Photos
import PhotosUI
import ContactsUI
import Vision
import StoreKit
import WidgetKit
import CoreImage
import ZujajCore

/// The parts of the app only Apple's own frameworks can do, asked for by the Kotlin code.
final class Side: NSObject, PhoneSide, PHPickerViewControllerDelegate, CNContactPickerDelegate {
    private var photosDone: (([String]) -> Void)?
    private var contactDone: ((String, String, String) -> Void)?

    private var top: UIViewController? {
        var c = UIApplication.shared.connectedScenes.compactMap { ($0 as? UIWindowScene)?.keyWindow }.first?.rootViewController
        while let p = c?.presentedViewController { c = p }
        return c
    }

    // MARK: photos
    func pickPhotos(max: Int32, done: @escaping ([String]) -> Void) {
        photosDone = done
        var cfg = PHPickerConfiguration(); cfg.filter = .images; cfg.selectionLimit = Int(max); cfg.selection = .ordered
        let p = PHPickerViewController(configuration: cfg); p.delegate = self
        guard let t = top else { done([]); return }
        t.present(p, animated: true)
    }
    func picker(_ picker: PHPickerViewController, didFinishPicking results: [PHPickerResult]) {
        picker.dismiss(animated: true)
        let done = photosDone; photosDone = nil
        Task {
            var out: [String] = []
            for r in results { if let s = await Self.copy(r.itemProvider) { out.append(s) } }
            await MainActor.run { done?(out) }
        }
    }
    /// An upright JPEG of at most 2600 points a side, whatever the photo was (HEIC, turned…).
    private static func copy(_ p: NSItemProvider) async -> String? {
        guard p.canLoadObject(ofClass: UIImage.self) else { return nil }
        let img: UIImage? = await withCheckedContinuation { c in p.loadObject(ofClass: UIImage.self) { o, _ in c.resume(returning: o as? UIImage) } }
        guard let i = img else { return nil }
        return save(i, 2600)
    }
    private static func save(_ i: UIImage, _ side: CGFloat) -> String? {
        let w = i.size.width * i.scale, h = i.size.height * i.scale, k = min(1, side / max(w, h))
        let f = UIGraphicsImageRendererFormat(); f.scale = 1; f.opaque = true
        let size = CGSize(width: (w * k).rounded(), height: (h * k).rounded())
        let d = UIGraphicsImageRenderer(size: size, format: f).jpegData(withCompressionQuality: 0.92) { _ in i.draw(in: CGRect(origin: .zero, size: size)) }
        let name = "in/\(UUID().uuidString).jpg"
        do { try d.write(to: URL(fileURLWithPath: ZujajCoreApp.shared.inbox(name: name))) } catch { return nil }
        return "/zujaj/files/" + name
    }
    func savePhoto(path: String, done: @escaping (KotlinBoolean) -> Void) {
        PHPhotoLibrary.requestAuthorization(for: .addOnly) { st in
            guard st == .authorized || st == .limited else { done(false); return }
            PHPhotoLibrary.shared().performChanges({ PHAssetCreationRequest.forAsset().addResource(with: .photo, fileURL: URL(fileURLWithPath: path), options: nil) }) { ok, _ in done(KotlinBoolean(bool: ok)) }
        }
    }

    // MARK: people
    func pickContact(done: @escaping (String, String, String) -> Void) {
        contactDone = done
        let p = CNContactPickerViewController(); p.delegate = self
        p.displayedPropertyKeys = [CNContactPhoneNumbersKey]
        p.predicateForEnablingContact = NSPredicate(format: "phoneNumbers.@count > 0")
        p.predicateForSelectionOfContact = NSPredicate(format: "phoneNumbers.@count == 1")
        top?.present(p, animated: true)
    }
    private func give(_ c: CNContact, _ n: String) {
        var photo = ""
        if let d = c.thumbnailImageData ?? c.imageData, let i = UIImage(data: d) { photo = Self.save(i, 600) ?? "" }
        contactDone?(CNContactFormatter.string(from: c, style: .fullName) ?? c.givenName, n, photo); contactDone = nil
    }
    func contactPicker(_ p: CNContactPickerViewController, didSelect c: CNContact) { give(c, c.phoneNumbers.first?.value.stringValue ?? "") }
    func contactPicker(_ p: CNContactPickerViewController, didSelect c: CNContactProperty) { give(c.contact, (c.value as? CNPhoneNumber)?.stringValue ?? "") }
    func contactPickerDidCancel(_ p: CNContactPickerViewController) { contactDone?("", "", ""); contactDone = nil }

    // MARK: the subject of a photo, for depth wallpapers
    func cutOut(photo: String, mask: String) -> Bool {
        guard let ci = CIImage(contentsOf: URL(fileURLWithPath: photo)) else { return false }
        let h = VNImageRequestHandler(ciImage: ci), r = VNGenerateForegroundInstanceMaskRequest()
        guard (try? h.perform([r])) != nil, let o = r.results?.first, let buf = try? o.generateScaledMaskForImage(forInstances: o.allInstances, from: h) else { return false }
        // white where the subject is → black with that opacity
        let m = CIImage(cvPixelBuffer: buf)
        let a = m.applyingFilter("CIColorMatrix", parameters: ["inputRVector": CIVector(x: 0, y: 0, z: 0, w: 0), "inputGVector": CIVector(x: 0, y: 0, z: 0, w: 0), "inputBVector": CIVector(x: 0, y: 0, z: 0, w: 0), "inputAVector": CIVector(x: 1, y: 0, z: 0, w: 0)])
        guard let cg = CIContext().createCGImage(a, from: m.extent, format: .RGBA8, colorSpace: CGColorSpace(name: CGColorSpace.sRGB)!), let d = UIImage(cgImage: cg).pngData() else { return false }
        return (try? d.write(to: URL(fileURLWithPath: mask))) != nil
    }

    // MARK: widgets, rating
    func reloadWidgets() { WidgetCenter.shared.reloadAllTimelines() }
    func review() {
        if let s = UIApplication.shared.connectedScenes.first(where: { $0.activationState == .foregroundActive }) as? UIWindowScene { Task { @MainActor in AppStore.requestReview(in: s) } }
    }

    // MARK: the App Store (StoreKit 2)
    private static let ids = ["zujaj_pro_monthly", "zujaj_pro_yearly", "zujaj_pro_lifetime", "zujaj_wallpapers_lifetime", "zujaj_wall_monthly", "zujaj_wall_yearly"]
    private var products: [String: Product] = [:]
    private var updates: Task<Void, Never>?
    func products(each: @escaping (String, String, KotlinBoolean) -> Void) {
        updates = Task { for await t in Transaction.updates { if case .verified(let v) = t { await v.finish() } } }
        Task { @MainActor in
            guard let l = try? await Product.products(for: Self.ids) else { return }
            for p in l { products[p.id] = p; each(p.id, p.displayPrice, KotlinBoolean(bool: p.subscription?.introductoryOffer?.paymentMode == .freeTrial)) }
        }
    }
    func buy(id: String, done: @escaping (String) -> Void) {
        Task { @MainActor in
            guard let p = products[id] else { done("error"); return }
            do {
                switch try await p.purchase() {
                case .success(.verified(let t)): await t.finish(); done("ok")
                case .success(.unverified): done("error")
                case .pending: done("pending")
                case .userCancelled: done("cancel")
                @unknown default: done("error")
                }
            } catch { done("error") }
        }
    }
    func owned(done: @escaping ([String]) -> Void) {
        Task {
            var out: [String] = []
            for await t in Transaction.currentEntitlements { if case .verified(let v) = t, v.revocationDate == nil { out.append(v.productID) } }
            done(out)
        }
    }
}
