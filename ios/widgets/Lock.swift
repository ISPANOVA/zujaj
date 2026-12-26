import WidgetKit
import SwiftUI
import AppIntents
import ZujajDraw

// The lock screen: drawn by the system in its own type, so it stays sharp and follows the user's clock colour.

struct LockShot: TimelineEntry { let date: Date; let i: LockInfo }

private func info(_ kind: Int32, _ opt: Int32, _ at: Date) async -> LockInfo {
    await withCheckedContinuation { c in lockLine.async { c.resume(returning: autoreleasepool { ZujajDrawing.shared.lock(kind: kind, opt: opt, at: at.timeIntervalSince1970) }); malloc_zone_pressure_relief(nil, 0) } }
}
/// Several moments ahead for what changes by the clock (each prayer), one for the rest.
private func moments(_ kind: Int32, _ opt: Int32) async -> Timeline<LockShot> {
    let first = await info(kind, opt, .now); var l = [LockShot(date: .now, i: first)]
    if kind <= 1 {
        while l.count < 7, let e = l.last, e.i.reloadAt > e.date.timeIntervalSince1970 { let d = Date(timeIntervalSince1970: e.i.reloadAt); l.append(LockShot(date: d, i: await info(kind, opt, d))) }
        return Timeline(entries: l, policy: .atEnd)
    }
    return Timeline(entries: l, policy: first.reloadAt > 0 ? .after(Date(timeIntervalSince1970: first.reloadAt)) : .never)
}
struct LockProvider: TimelineProvider {
    let kind: Int32
    func placeholder(in context: Context) -> LockShot { LockShot(date: .now, i: LockInfo(title: "Zujaj", big: "12:00", sub: "", foot: "", value: 0.5, from: 0, to: 0, icon: "moon.stars.fill", rows: [], img1: nil, img2: nil, reloadAt: 0, tap: "zujaj://open/home", arabic: false)) }
    func getSnapshot(in context: Context, completion: @escaping (LockShot) -> Void) { Task { await lockPictures(); completion(LockShot(date: .now, i: await info(kind, -1, .now))) } }
    func getTimeline(in context: Context, completion: @escaping (Timeline<LockShot>) -> Void) { Task { completion(await moments(kind, -1)) } }
}

// MARK: - The two with a question: which event, which club

enum Occasion: Int, AppEnum {
    case ramadan = 0, fitr, adha, newYear
    static var typeDisplayRepresentation: TypeDisplayRepresentation = "Event"
    static var caseDisplayRepresentations: [Occasion: DisplayRepresentation] = [.ramadan: "Ramadan", .fitr: "Eid al-Fitr", .adha: "Eid al-Adha", .newYear: "New Year"]
}
struct ChooseEvent: WidgetConfigurationIntent {
    static var title: LocalizedStringResource = "Event"
    @Parameter(title: "Event", default: .ramadan) var event: Occasion
}
struct Club: AppEntity {
    let id: Int
    let name: String
    static var typeDisplayRepresentation: TypeDisplayRepresentation = "Club"
    static var defaultQuery = Clubs()
    var displayRepresentation: DisplayRepresentation { DisplayRepresentation(title: "\(name)") }
}
struct Clubs: EntityQuery {
    private func all() async -> [Club] { await withCheckedContinuation { c in lockLine.async { c.resume(returning: ZujajDrawing.shared.clubs().map { Club(id: Int($0.id), name: $0.name) }) } } }
    func entities(for ids: [Int]) async throws -> [Club] { await all().filter { ids.contains($0.id) } }
    func suggestedEntities() async throws -> [Club] { await all() }
}
struct ChooseClub: WidgetConfigurationIntent {
    static var title: LocalizedStringResource = "Club"
    @Parameter(title: "Club") var club: Club?
}
struct EventProvider: AppIntentTimelineProvider {
    func placeholder(in context: Context) -> LockShot { LockProvider(kind: 7).placeholder(in: context) }
    func snapshot(for c: ChooseEvent, in context: Context) async -> LockShot { LockShot(date: .now, i: await info(7, Int32(c.event.rawValue), .now)) }
    func timeline(for c: ChooseEvent, in context: Context) async -> Timeline<LockShot> { await moments(7, Int32(c.event.rawValue)) }
}
struct ClubProvider: AppIntentTimelineProvider {
    func placeholder(in context: Context) -> LockShot { LockProvider(kind: 5).placeholder(in: context) }
    func snapshot(for c: ChooseClub, in context: Context) async -> LockShot { LockShot(date: .now, i: await info(5, Int32(c.club?.id ?? -1), .now)) }
    func timeline(for c: ChooseClub, in context: Context) async -> Timeline<LockShot> { await moments(5, Int32(c.club?.id ?? -1)) }
}

// MARK: - The looks

struct LockView: View {
    @Environment(\.widgetFamily) private var real
    let kind: Int32
    let e: LockShot
    var drawnAs: WidgetFamily? = nil
    private var family: WidgetFamily { drawnAs ?? real }
    private var i: LockInfo { e.i }
    private var next: Date { Date(timeIntervalSince1970: i.to) }
    private func f(_ s: CGFloat, _ w: Font.Weight = .semibold) -> Font { .system(size: s, weight: w, design: .rounded) }

    var body: some View {
        Group {
            switch family {
            case .accessoryInline: line
            case .accessoryCircular: round
            default: wide
            }
        }
        .environment(\.layoutDirection, i.arabic ? .rightToLeft : .leftToRight)
        .widgetURL(URL(string: i.tap))
        .containerBackground(.clear, for: .widget)
    }

    // above the clock: one line
    private var line: some View {
        let s: String = switch kind {
        case 2: "\(i.title) \(i.foot)"
        case 3: "\(i.title) \(i.big)"
        case 5: "\(i.title) \(i.big) \(i.sub)"
        case 7: "\(i.title): \(i.big) \(i.sub)"
        default: "\(i.title) \(i.big)"
        }
        return Label(s, systemImage: i.icon)
    }

    // the round ones
    @ViewBuilder private var round: some View {
        switch kind {
        case 0, 1:
            ZStack {
                AccessoryWidgetBackground()
                ProgressView(timerInterval: Date(timeIntervalSince1970: i.from)...max(next, Date(timeIntervalSince1970: i.from + 1)), countsDown: false) { EmptyView() } currentValueLabel: { EmptyView() }.progressViewStyle(.circular)
                VStack(spacing: 0) { Text(i.title).font(f(12)).widgetAccentable(); Text(i.big.split(separator: " ").first.map(String.init) ?? i.big).font(f(15, .bold)) }.minimumScaleFactor(0.6).lineLimit(1).padding(8)
            }
        case 2:
            ZStack { AccessoryWidgetBackground(); VStack(spacing: -2) { Text(i.title).font(f(11)).widgetAccentable(); Text(i.big).font(f(26, .bold)) }.minimumScaleFactor(0.6).lineLimit(1).padding(6) }
        case 3:
            Button(intent: Press(cmd: "lockbead", arg: "0|1")) { gauge(i.big, nil) }.buttonStyle(.plain)
        case 5:
            ZStack { AccessoryWidgetBackground(); VStack(spacing: 1) { badge(i.img1, 24); Text(i.big).font(f(12, .bold)); Text(i.foot).font(f(9)) }.minimumScaleFactor(0.6).lineLimit(1).padding(6) }
        case 7: gauge(i.big, i.title)
        case 4: Gauge(value: i.value) { Image(systemName: i.icon) } currentValueLabel: { Text(i.big).font(f(17, .bold)) }.gaugeStyle(.accessoryCircular)
        default: Gauge(value: i.value) { Image(systemName: i.icon) } currentValueLabel: { Text(i.big).font(f(16, .bold)).minimumScaleFactor(0.6) }.gaugeStyle(.accessoryCircularCapacity)
        }
    }
    private func gauge(_ big: String, _ small: String?) -> some View {
        Gauge(value: i.value) { EmptyView() } currentValueLabel: { VStack(spacing: -1) { Text(big).font(f(small == nil ? 22 : 18, .bold)); if let s = small { Text(s).font(f(9)) } }.minimumScaleFactor(0.5).lineLimit(1) }.gaugeStyle(.accessoryCircularCapacity)
    }
    @ViewBuilder private func badge(_ p: String?, _ s: CGFloat) -> some View {
        if let p, let u = UIImage(contentsOfFile: p) { Image(uiImage: u).resizable().scaledToFit().frame(width: s, height: s) } else { Image(systemName: "soccerball").font(.system(size: s * 0.8)) }
    }

    // the wide ones
    @ViewBuilder private var wide: some View {
        switch kind {
        case 0:
            VStack(alignment: .leading, spacing: 2) {
                HStack { Label(i.title, systemImage: i.icon).font(f(16, .bold)).widgetAccentable(); Spacer(minLength: 4); Text(i.big).font(f(16, .bold)) }
                ProgressView(timerInterval: Date(timeIntervalSince1970: i.from)...max(next, Date(timeIntervalSince1970: i.from + 1)), countsDown: false) { EmptyView() } currentValueLabel: { EmptyView() }
                HStack(spacing: 4) { Text(i.arabic ? "باقي" : "In"); Text(next, style: .timer).monospacedDigit().multilineTextAlignment(.leading); Spacer(minLength: 0); Text(i.sub).lineLimit(1) }.font(f(13)).opacity(0.85)
            }.lineLimit(1).minimumScaleFactor(0.7)
        case 1:
            HStack(spacing: 0) {
                ForEach(Array(i.rows.enumerated()), id: \.offset) { _, r in
                    VStack(spacing: 3) { Text(r.name).font(f(11)); Text(r.value).font(f(12, .bold)) }
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                        .background { if r.on { RoundedRectangle(cornerRadius: 9).fill(.white.opacity(0.22)) } }
                        .opacity(r.on ? 1 : 0.75)
                }
            }.lineLimit(1).minimumScaleFactor(0.6)
        case 2:
            HStack(spacing: 10) {
                Text(i.big).font(f(44, .bold)).widgetAccentable()
                VStack(alignment: .leading, spacing: 1) { Text(i.title).font(f(16, .bold)); Text(i.sub).font(f(13)).opacity(0.85); Text(i.foot).font(f(12)).opacity(0.75) }
                Spacer(minLength: 0)
            }.lineLimit(1).minimumScaleFactor(0.6)
        case 3:
            Button(intent: Press(cmd: "lockbead", arg: "0|1")) {
                HStack(spacing: 10) {
                    Gauge(value: i.value) { EmptyView() } currentValueLabel: { Text(i.big).font(f(20, .bold)) }.gaugeStyle(.accessoryCircularCapacity)
                    VStack(alignment: .leading, spacing: 2) { Text(i.title).font(f(17, .bold)).widgetAccentable(); Text(i.sub).font(f(13)).opacity(0.8) }
                    Spacer(minLength: 0)
                }.lineLimit(1).minimumScaleFactor(0.6).contentShape(Rectangle())
            }.buttonStyle(.plain)
        case 4:
            HStack(spacing: 8) {
                Image(systemName: i.icon).font(.system(size: 28)).widgetAccentable()
                Text(i.big).font(f(32, .bold))
                VStack(alignment: .leading, spacing: 1) { Text(i.title).font(f(13, .bold)); Text(i.sub).font(f(12)); Text(i.foot).font(f(12)).opacity(0.8) }
                Spacer(minLength: 0)
            }.lineLimit(1).minimumScaleFactor(0.6)
        case 5:
            HStack(spacing: 4) {
                VStack(spacing: 2) { badge(i.img1, 30); Text(i.title).font(f(11)) }.frame(maxWidth: .infinity)
                VStack(spacing: 1) { Text(i.big).font(f(19, .bold)).widgetAccentable(); Text(i.foot).font(f(11)).opacity(0.85) }.fixedSize(horizontal: false, vertical: true).frame(maxWidth: .infinity)
                VStack(spacing: 2) { badge(i.img2, 30); Text(i.sub).font(f(11)) }.frame(maxWidth: .infinity)
            }.lineLimit(1).minimumScaleFactor(0.55)
        default:
            VStack(alignment: .leading, spacing: 3) {
                HStack { Label(i.title, systemImage: i.icon).font(f(15, .bold)).widgetAccentable(); Spacer(minLength: 4); Text(i.big).font(f(18, .bold)) }
                Gauge(value: i.value) { EmptyView() }.gaugeStyle(.accessoryLinearCapacity)
                HStack { Text(i.sub); Spacer(minLength: 4); Text(i.foot) }.font(f(12)).opacity(0.8)
            }.lineLimit(1).minimumScaleFactor(0.6)
        }
    }
}

/// For the automatic test only (the app leaves a note in test runs): every kind as a picture, since a simulator without a screen paints lock-screen widgets grey.
@MainActor private var drew = false
@MainActor private func lockPictures() async {
    guard !drew, let g = FileManager.default.containerURL(forSecurityApplicationGroupIdentifier: "group.com.smrh.zujaj") else { return }
    let note = g.appendingPathComponent("Zujaj/files/lock_test"); guard FileManager.default.fileExists(atPath: note.path) else { return }
    drew = true
    for kind in Int32(0)...8 {
        let i = await info(kind, kind == 5 ? 24 : 0, .now)
        for (n, f, w, h) in [("wide", WidgetFamily.accessoryRectangular, 162.0, 72.0), ("round", .accessoryCircular, 72.0, 72.0), ("line", .accessoryInline, 230.0, 26.0)] {
            let r = ImageRenderer(content: LockView(kind: kind, e: LockShot(date: .now, i: i), drawnAs: f).frame(width: w, height: h).foregroundStyle(.white).background(Color(red: 0.2, green: 0.25, blue: 0.4)).environment(\.colorScheme, .dark)); r.scale = 3
            if let d = r.uiImage?.pngData() { try? d.write(to: g.appendingPathComponent("Zujaj/files/locktest_\(kind)_\(n).png")) }
        }
    }
}

// MARK: - The kinds

private let places: [WidgetFamily] = [.accessoryRectangular, .accessoryCircular, .accessoryInline]
private func plain(_ kind: Int32, _ id: String, _ name: LocalizedStringKey, _ about: LocalizedStringKey, _ f: [WidgetFamily] = places) -> some WidgetConfiguration {
    StaticConfiguration(kind: "zujaj.lock." + id, provider: LockProvider(kind: kind)) { LockView(kind: kind, e: $0) }.configurationDisplayName(name).description(about).supportedFamilies(f)
}
struct LockPrayer: Widget { var body: some WidgetConfiguration { plain(0, "prayer", "Next prayer", "Its time and what is left.") } }
struct LockPrayers: Widget { var body: some WidgetConfiguration { plain(1, "prayers", "Today's prayers", "The five times.", [.accessoryRectangular]) } }
struct LockDate: Widget { var body: some WidgetConfiguration { plain(2, "date", "Date", "Both calendars.") } }
struct LockBeads: Widget { var body: some WidgetConfiguration { plain(3, "beads", "Tasbih", "Tap to count.", [.accessoryRectangular, .accessoryCircular]) } }
struct LockWeather: Widget { var body: some WidgetConfiguration { plain(4, "weather", "Weather", "Now, high and low.") } }
struct LockYear: Widget { var body: some WidgetConfiguration { plain(6, "year", "The year", "How much of it has passed.") } }
struct LockBattery: Widget { var body: some WidgetConfiguration { plain(8, "battery", "Battery", "The iPhone's charge.") } }
struct LockMatch: Widget {
    var body: some WidgetConfiguration {
        AppIntentConfiguration(kind: "zujaj.lock.match", intent: ChooseClub.self, provider: ClubProvider()) { LockView(kind: 5, e: $0) }.configurationDisplayName("Match").description("Your club's match or score.").supportedFamilies(places)
    }
}
struct LockEvent: Widget {
    var body: some WidgetConfiguration {
        AppIntentConfiguration(kind: "zujaj.lock.event", intent: ChooseEvent.self, provider: EventProvider()) { LockView(kind: 7, e: $0) }.configurationDisplayName("Countdown").description("Days to Ramadan, the Eids or the New Year.").supportedFamilies(places)
    }
}
struct LockBundle: WidgetBundle {
    var body: some Widget { LockPrayer(); LockPrayers(); LockDate(); LockBeads(); LockWeather(); LockMatch(); LockEvent(); LockYear(); LockBattery() }
}
