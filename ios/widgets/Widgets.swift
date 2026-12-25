import WidgetKit
import SwiftUI
import AppIntents
import ZujajDraw

/// Kotlin draws one design at a time; the pictures are files the app and its widgets share.
private let line = DispatchQueue(label: "zujaj.draw")
private func drawing<T>(_ work: @escaping () -> T) async -> T {
    await withCheckedContinuation { c in line.async { c.resume(returning: autoreleasepool { work() }) } }
}

// MARK: - Which design

struct Design: AppEntity {
    let id: Int
    let name: String
    let size: String
    static var typeDisplayRepresentation: TypeDisplayRepresentation = "Design"
    static var defaultQuery = Designs()
    var displayRepresentation: DisplayRepresentation { DisplayRepresentation(title: "\(name)", subtitle: "\(size)") }
}
struct Designs: EntityQuery {
    private func all() async -> [Design] { await drawing { ZujajDrawing.shared.designs().map { Design(id: Int($0.id), name: $0.name, size: $0.size) } } }
    func entities(for ids: [Int]) async throws -> [Design] { await all().filter { ids.contains($0.id) } }
    func suggestedEntities() async throws -> [Design] { await all() }
}
enum Spot: Int, AppEnum {
    case off = 0, topLeft, topRight, middleLeft, middleRight, bottomLeft, bottomRight
    static var typeDisplayRepresentation: TypeDisplayRepresentation = "Place"
    static var caseDisplayRepresentations: [Spot: DisplayRepresentation] = [.off: "Off", .topLeft: "Top left", .topRight: "Top right", .middleLeft: "Middle left", .middleRight: "Middle right", .bottomLeft: "Bottom left", .bottomRight: "Bottom right"]
}
struct ChooseDesign: WidgetConfigurationIntent {
    static var title: LocalizedStringResource = "Choose a design"
    static var description = IntentDescription("Shows one of the designs you saved in Zujaj.")
    @Parameter(title: "Design") var design: Design?
    @Parameter(title: "See-through at", default: .off) var spot: Spot
}

/// A button on the picture: tasbih, habits, prayers, counters, music…
struct Press: AppIntent {
    static var title: LocalizedStringResource = "Press"
    static var isDiscoverable = false
    @Parameter(title: "cmd") var cmd: String
    @Parameter(title: "arg") var arg: String
    init() {}
    init(cmd: String, arg: String) { self.cmd = cmd; self.arg = arg }
    func perform() async throws -> some IntentResult {
        let c = cmd, a = arg
        await drawing { ZujajDrawing.shared.press(cmd: c, arg: a) }
        return .result()
    }
}

// MARK: - The timeline

struct Hit: Hashable { let r: CGRect; let url: URL?; let cmd: String; let arg: String }
struct Shot: TimelineEntry { let date: Date; let file: String?; let hits: [Hit]; let tap: URL?; var arabic = false; var name = "Zujaj"; var back: String? = nil }

struct Provider: AppIntentTimelineProvider {
    private func index(_ f: WidgetFamily) -> Int32 {
        switch f { case .systemSmall: return 0; case .systemMedium: return 1; case .accessoryRectangular: return 3; case .accessoryCircular: return 4; default: return 2 }
    }
    private func empty() async -> Shot { Shot(date: .now, file: nil, hits: [], tap: nil, arabic: await drawing { ZujajDrawing.shared.arabic() }) }
    func placeholder(in context: Context) -> Shot { Shot(date: .now, file: nil, hits: [], tap: nil) }

    private func plan(_ c: ChooseDesign, _ x: Context, only: Bool) async -> (shots: [Shot], next: Date)? {
        let id = Int32(c.design?.id ?? 0), fam = index(x.family), w = Double(x.displaySize.width), h = Double(x.displaySize.height)
        let scale = Double(x.environmentVariants.displayScale?.max() ?? 3)
        let spot = Int32(c.spot.rawValue)
        let slot = "\(id)_\(fam)_\(Int(w))"
        return await drawing {
            guard let p = ZujajDrawing.shared.plan(id: id, family: fam, w: w, h: h, scale: scale, slot: slot, only: only, spot: spot) else { return nil }
            let hits = p.hits.map { Hit(r: CGRect(x: $0.x, y: $0.y, width: $0.w, height: $0.h), url: $0.url.flatMap { URL(string: $0) }, cmd: $0.cmd, arg: $0.arg) }
            let tap = URL(string: p.tapUrl)
            return (p.shots.map { Shot(date: Date(timeIntervalSince1970: $0.at), file: $0.file, hits: hits, tap: tap, name: p.name, back: p.back) }, Date(timeIntervalSince1970: p.reloadAt))
        }
    }
    func snapshot(for c: ChooseDesign, in x: Context) async -> Shot {
        if let p = await plan(c, x, only: true), let s = p.shots.first { return s }
        return await empty()
    }
    func timeline(for c: ChooseDesign, in x: Context) async -> Timeline<Shot> {
        let id = Int32(c.design?.id ?? 0), fam = index(x.family)
        await drawing { ZujajDrawing.shared.refresh(id: id, family: fam) }
        guard let p = await plan(c, x, only: false), !p.shots.isEmpty else { return Timeline(entries: [await empty()], policy: .never) }
        return Timeline(entries: p.shots, policy: .after(p.next))
    }
}

// MARK: - The picture

struct ShotView: View {
    @Environment(\.widgetFamily) private var family
    let e: Shot
    var body: some View {
        if let f = e.file, let img = UIImage(contentsOfFile: f) {
            GeometryReader { g in
                ZStack(alignment: .topLeading) {
                    if let b = e.back, let w = UIImage(contentsOfFile: b) { picture(w).frame(width: g.size.width, height: g.size.height) }
                    picture(img).frame(width: g.size.width, height: g.size.height)
                    if family != .accessoryCircular && family != .accessoryRectangular {
                        ForEach(e.hits, id: \.self) { h in
                            Group {
                                if h.cmd.isEmpty {
                                    // a small widget has one tap for all of it, so links only work on the bigger ones
                                    if family != .systemSmall, let u = h.url { Link(destination: u) { Color.white.opacity(0.001) } }
                                } else {
                                    Button(intent: Press(cmd: h.cmd, arg: h.arg)) { Color.white.opacity(0.001).contentShape(Rectangle()) }.buttonStyle(.plain)
                                }
                            }
                            .frame(width: max(h.r.width, 1), height: max(h.r.height, 1)).offset(x: h.r.minX, y: h.r.minY)
                        }
                    }
                }
            }
            .accessibilityLabel(e.name)
            .widgetURL(family == .systemSmall ? (e.hits.first { $0.cmd.isEmpty }?.url ?? e.tap) : e.tap)
        } else { hint }
    }
    @ViewBuilder private func picture(_ i: UIImage) -> some View {
        if #available(iOS 18.0, *) { Image(uiImage: i).resizable().widgetAccentedRenderingMode(.fullColor) } else { Image(uiImage: i).resizable() }
    }
    private var hint: some View {
        VStack(spacing: 8) {
            Image(systemName: "plus.circle").font(.system(size: family == .accessoryCircular ? 20 : 30, weight: .light)).foregroundStyle(Color(red: 0.906, green: 0.718, blue: 0.373))
            if family != .accessoryCircular {
                Text(e.arabic ? "افتح زجاج واحفظ تصميم" : "Open Zujaj and save a design").font(.footnote.weight(.semibold)).multilineTextAlignment(.center).foregroundStyle(.white)
            }
        }
        .padding(10).frame(maxWidth: .infinity, maxHeight: .infinity)
    }
}

@main
struct ZujajWidget: Widget {
    var body: some WidgetConfiguration {
        AppIntentConfiguration(kind: "zujaj", intent: ChooseDesign.self, provider: Provider()) { e in
            ShotView(e: e).containerBackground(Color(red: 0.055, green: 0.055, blue: 0.078), for: .widget)
        }
        .configurationDisplayName("Zujaj")
        .description("Your own design from Zujaj. Hold it → Edit Widget to choose another.")
        .supportedFamilies([.systemSmall, .systemMedium, .systemLarge, .accessoryRectangular, .accessoryCircular])
        .contentMarginsDisabled()
    }
}
