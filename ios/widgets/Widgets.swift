import WidgetKit
import SwiftUI
import AppIntents
import ZujajDraw

/// Kotlin draws one design at a time; the pictures are files the app and its widgets share.
private let line = DispatchQueue(label: "zujaj.draw")
var lockLine: DispatchQueue { line }
private func drawing<T>(_ work: @escaping () -> T) async -> T {
    await withCheckedContinuation { c in line.async { c.resume(returning: autoreleasepool { work() }); malloc_zone_pressure_relief(nil, 0) } }
}

// MARK: - Which design

/// A saved design ("s12") or a ready-made one ("cclock_classic").
struct Design: AppEntity {
    let id: String
    let name: String
    let size: String
    let style: String
    static var typeDisplayRepresentation: TypeDisplayRepresentation = "Design"
    static var defaultQuery = Designs()
    var displayRepresentation: DisplayRepresentation { DisplayRepresentation(title: "\(name)", subtitle: "\(size)", image: picture) }
    var picture: DisplayRepresentation.Image? {
        let f = Bundle.main.bundleURL.deletingLastPathComponent().deletingLastPathComponent().appendingPathComponent("zassets/thumbs/\(style).jpg")
        return (try? Data(contentsOf: f, options: .mappedIfSafe)).map { DisplayRepresentation.Image(data: $0) }
    }
    /// what one kind of widget offers: the user's own first, then the ready-made ones by category
    static func list(_ group: Int32) async -> IntentItemCollection<Design> {
        let all: [(String, Design)] = await drawing { ZujajDrawing.shared.designs(group: group).map { ($0.section, Design(id: $0.id, name: $0.name, size: $0.size, style: $0.style)) } }
        var order: [String] = []; var by: [String: [Design]] = [:]
        for (s, d) in all { if by[s] == nil { order.append(s) }; by[s, default: []].append(d) }
        return IntentItemCollection(sections: order.map { s in
            IntentItemSection<Design>(LocalizedStringResource(stringLiteral: s), items: by[s]!.map { IntentItem($0, title: LocalizedStringResource(stringLiteral: $0.name), subtitle: LocalizedStringResource(stringLiteral: $0.size), image: $0.picture) })
        })
    }
}
struct Designs: EntityQuery {
    func entities(for ids: [String]) async throws -> [Design] { await drawing { ZujajDrawing.shared.find(ids: ids).map { Design(id: $0.id, name: $0.name, size: $0.size, style: $0.style) } } }
    func suggestedEntities() async throws -> [Design] { await drawing { ZujajDrawing.shared.designs(group: 0).map { Design(id: $0.id, name: $0.name, size: $0.size, style: $0.style) } } }
}
enum Spot: Int, AppEnum {
    case off = 0, topLeft, topRight, middleLeft, middleRight, bottomLeft, bottomRight
    static var typeDisplayRepresentation: TypeDisplayRepresentation = "Place"
    static var caseDisplayRepresentations: [Spot: DisplayRepresentation] = [.off: "Off", .topLeft: "Top left", .topRight: "Top right", .middleLeft: "Middle left", .middleRight: "Middle right", .bottomLeft: "Bottom left", .bottomRight: "Bottom right"]
}
enum Back: Int, AppEnum {
    case design = 0, none, black, white, grey, navy, purple, green, maroon, gold, glass
    static var typeDisplayRepresentation: TypeDisplayRepresentation = "Background"
    static var caseDisplayRepresentations: [Back: DisplayRepresentation] = [.design: "As in the design", .none: "No card", .black: "Black", .white: "White", .grey: "Grey", .navy: "Navy", .purple: "Purple", .green: "Green", .maroon: "Maroon", .gold: "Gold", .glass: "Glass"]
}
enum Ink: Int, AppEnum {
    case design = 0, white, black, gold, red, blue, green, purple, pink, orange
    static var typeDisplayRepresentation: TypeDisplayRepresentation = "Colour"
    static var caseDisplayRepresentations: [Ink: DisplayRepresentation] = [.design: "As in the design", .white: "White", .black: "Black", .gold: "Gold", .red: "Red", .blue: "Blue", .green: "Green", .purple: "Purple", .pink: "Pink", .orange: "Orange"]
}
/// "Edit Widget": the same questions for every kind (Groups.swift).
protocol Choice: WidgetConfigurationIntent {
    static var group: Int32 { get }
    var design: Design? { get }
    var back: Back { get }
    var ink: Ink { get }
    var accent: Ink { get }
    var spot: Spot { get }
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

struct Provider<I: Choice>: AppIntentTimelineProvider {
    typealias Entry = Shot
    typealias Intent = I
    private func index(_ f: WidgetFamily) -> Int32 { switch f { case .systemSmall: return 0; case .systemMedium: return 1; default: return 2 } }
    private func empty() async -> Shot { Shot(date: .now, file: nil, hits: [], tap: nil, arabic: await drawing { ZujajDrawing.shared.arabic() }) }
    func placeholder(in context: Context) -> Shot { Shot(date: .now, file: nil, hits: [], tap: nil) }

    private func plan(_ c: I, _ x: Context, only: Bool) async -> (shots: [Shot], next: Date)? {
        let id = c.design?.id ?? "", fam = index(x.family), w = Double(x.displaySize.width), h = Double(x.displaySize.height)
        let scale = Double(x.environmentVariants.displayScale?.max() ?? 3)
        let spot = Int32(c.spot.rawValue), back = Int32(c.back.rawValue), ink = Int32(c.ink.rawValue), accent = Int32(c.accent.rawValue)
        let slot = "\(I.group)_\(id)_\(fam)_\(Int(w))_\(back)_\(ink)_\(accent)_\(spot)"
        return await drawing {
            guard let p = ZujajDrawing.shared.plan(id: id, group: I.group, family: fam, w: w, h: h, scale: scale, slot: slot, only: only, spot: spot, back: back, ink: ink, accent: accent) else { return nil }
            let hits = p.hits.map { Hit(r: CGRect(x: $0.x, y: $0.y, width: $0.w, height: $0.h), url: $0.url.flatMap { URL(string: $0) }, cmd: $0.cmd, arg: $0.arg) }
            let tap = URL(string: p.tapUrl)
            return (p.shots.map { Shot(date: Date(timeIntervalSince1970: $0.at), file: $0.file, hits: hits, tap: tap, name: p.name, back: p.back) }, Date(timeIntervalSince1970: p.reloadAt))
        }
    }
    func snapshot(for c: I, in x: Context) async -> Shot {
        if let p = await plan(c, x, only: true), let s = p.shots.first { return s }
        return await empty()
    }
    func timeline(for c: I, in x: Context) async -> Timeline<Shot> {
        let id = c.design?.id ?? "", fam = index(x.family)
        await drawing { ZujajDrawing.shared.refresh(id: id, group: I.group, family: fam) }
        guard let p = await plan(c, x, only: false), !p.shots.isEmpty else { return Timeline(entries: [await empty()], policy: .after(.now + 600)) }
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
            .accessibilityLabel(e.name)
            .widgetURL(family == .systemSmall ? (e.hits.first { $0.cmd.isEmpty }?.url ?? e.tap) : e.tap)
        } else { hint }
    }
    @ViewBuilder private func picture(_ i: UIImage) -> some View {
        if #available(iOS 18.0, *) { Image(uiImage: i).resizable().widgetAccentedRenderingMode(.fullColor) } else { Image(uiImage: i).resizable() }
    }
    private var hint: some View {
        VStack(spacing: 8) {
            Image(systemName: "plus.circle").font(.system(size: 30, weight: .light)).foregroundStyle(Color(red: 0.906, green: 0.718, blue: 0.373))
            Text(e.arabic ? "افتح زجاج" : "Open Zujaj").font(.footnote.weight(.semibold)).multilineTextAlignment(.center).foregroundStyle(.white)
        }
        .padding(10).frame(maxWidth: .infinity, maxHeight: .infinity)
    }
}

func zujaj<I: Choice>(_ kind: String, _ i: I.Type, _ name: LocalizedStringKey, _ about: LocalizedStringKey) -> some WidgetConfiguration {
    AppIntentConfiguration(kind: kind, intent: i, provider: Provider<I>()) { e in
        ShotView(e: e).containerBackground(Color(red: 0.055, green: 0.055, blue: 0.078), for: .widget)
    }
    .configurationDisplayName(name).description(about)
    .supportedFamilies([.systemSmall, .systemMedium, .systemLarge])
    .contentMarginsDisabled()
}

@main
struct ZujajBundle: WidgetBundle {
    var body: some Widget { HomeBundle().body; LockBundle().body }
}
