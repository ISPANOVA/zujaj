import WidgetKit
import SwiftUI
import AppIntents

// One widget kind per family of designs, so the gallery shows a real picture of each. Numbers = `groups` in Bridge.kt.

struct AllOptions: DynamicOptionsProvider { func results() async throws -> IntentItemCollection<Design> { await Design.list(0) } }
struct ChooseAll: Choice {
    static var title: LocalizedStringResource = "Choose a design"
    static var description = IntentDescription("Any design, with your background and colours.")
    static let group: Int32 = 0
    @Parameter(title: "Design", optionsProvider: AllOptions()) var design: Design?
    @Parameter(title: "Background", default: .design) var back: Back
    @Parameter(title: "Text colour", default: .design) var ink: Ink
    @Parameter(title: "Accent colour", default: .design) var accent: Ink
    @Parameter(title: "See-through at", default: .off) var spot: Spot
}
struct AllWidget: Widget { var body: some WidgetConfiguration { zujaj("zujaj", ChooseAll.self, "Zujaj", "Any design. Hold it → Edit Widget to choose one and its colours.") } }

struct ClocksOptions: DynamicOptionsProvider { func results() async throws -> IntentItemCollection<Design> { await Design.list(1) } }
struct ChooseClocks: Choice {
    static var title: LocalizedStringResource = "Choose a design"
    static var description = IntentDescription("Any design, with your background and colours.")
    static let group: Int32 = 1
    @Parameter(title: "Design", optionsProvider: ClocksOptions()) var design: Design?
    @Parameter(title: "Background", default: .design) var back: Back
    @Parameter(title: "Text colour", default: .design) var ink: Ink
    @Parameter(title: "Accent colour", default: .design) var accent: Ink
    @Parameter(title: "See-through at", default: .off) var spot: Spot
}
struct ClocksWidget: Widget { var body: some WidgetConfiguration { zujaj("zujaj.clocks", ChooseClocks.self, "Clocks", "Analogue, digital and live clocks.") } }

struct DatesOptions: DynamicOptionsProvider { func results() async throws -> IntentItemCollection<Design> { await Design.list(2) } }
struct ChooseDates: Choice {
    static var title: LocalizedStringResource = "Choose a design"
    static var description = IntentDescription("Any design, with your background and colours.")
    static let group: Int32 = 2
    @Parameter(title: "Design", optionsProvider: DatesOptions()) var design: Design?
    @Parameter(title: "Background", default: .design) var back: Back
    @Parameter(title: "Text colour", default: .design) var ink: Ink
    @Parameter(title: "Accent colour", default: .design) var accent: Ink
    @Parameter(title: "See-through at", default: .off) var spot: Spot
}
struct DatesWidget: Widget { var body: some WidgetConfiguration { zujaj("zujaj.dates", ChooseDates.self, "Dates and counters", "Calendars, Arabic calligraphy and countdowns.") } }

struct IslamicOptions: DynamicOptionsProvider { func results() async throws -> IntentItemCollection<Design> { await Design.list(3) } }
struct ChooseIslamic: Choice {
    static var title: LocalizedStringResource = "Choose a design"
    static var description = IntentDescription("Any design, with your background and colours.")
    static let group: Int32 = 3
    @Parameter(title: "Design", optionsProvider: IslamicOptions()) var design: Design?
    @Parameter(title: "Background", default: .design) var back: Back
    @Parameter(title: "Text colour", default: .design) var ink: Ink
    @Parameter(title: "Accent colour", default: .design) var accent: Ink
    @Parameter(title: "See-through at", default: .off) var spot: Spot
}
struct IslamicWidget: Widget { var body: some WidgetConfiguration { zujaj("zujaj.islamic", ChooseIslamic.self, "Prayers and Islamic", "Prayer times, athkar, tasbih and Quran.") } }

struct WeatherOptions: DynamicOptionsProvider { func results() async throws -> IntentItemCollection<Design> { await Design.list(4) } }
struct ChooseWeather: Choice {
    static var title: LocalizedStringResource = "Choose a design"
    static var description = IntentDescription("Any design, with your background and colours.")
    static let group: Int32 = 4
    @Parameter(title: "Design", optionsProvider: WeatherOptions()) var design: Design?
    @Parameter(title: "Background", default: .design) var back: Back
    @Parameter(title: "Text colour", default: .design) var ink: Ink
    @Parameter(title: "Accent colour", default: .design) var accent: Ink
    @Parameter(title: "See-through at", default: .off) var spot: Spot
}
struct WeatherWidget: Widget { var body: some WidgetConfiguration { zujaj("zujaj.weather", ChooseWeather.self, "Weather", "Now, the hours and the days ahead.") } }

struct SportOptions: DynamicOptionsProvider { func results() async throws -> IntentItemCollection<Design> { await Design.list(5) } }
struct ChooseSport: Choice {
    static var title: LocalizedStringResource = "Choose a design"
    static var description = IntentDescription("Any design, with your background and colours.")
    static let group: Int32 = 5
    @Parameter(title: "Design", optionsProvider: SportOptions()) var design: Design?
    @Parameter(title: "Background", default: .design) var back: Back
    @Parameter(title: "Text colour", default: .design) var ink: Ink
    @Parameter(title: "Accent colour", default: .design) var accent: Ink
    @Parameter(title: "See-through at", default: .off) var spot: Spot
}
struct SportWidget: Widget { var body: some WidgetConfiguration { zujaj("zujaj.sport", ChooseSport.self, "Football", "Your team, live scores and tables.") } }

struct PhotosOptions: DynamicOptionsProvider { func results() async throws -> IntentItemCollection<Design> { await Design.list(6) } }
struct ChoosePhotos: Choice {
    static var title: LocalizedStringResource = "Choose a design"
    static var description = IntentDescription("Any design, with your background and colours.")
    static let group: Int32 = 6
    @Parameter(title: "Design", optionsProvider: PhotosOptions()) var design: Design?
    @Parameter(title: "Background", default: .design) var back: Back
    @Parameter(title: "Text colour", default: .design) var ink: Ink
    @Parameter(title: "Accent colour", default: .design) var accent: Ink
    @Parameter(title: "See-through at", default: .off) var spot: Spot
}
struct PhotosWidget: Widget { var body: some WidgetConfiguration { zujaj("zujaj.photos", ChoosePhotos.self, "Photos and quotes", "Photos, people and words.") } }

struct ToolsOptions: DynamicOptionsProvider { func results() async throws -> IntentItemCollection<Design> { await Design.list(7) } }
struct ChooseTools: Choice {
    static var title: LocalizedStringResource = "Choose a design"
    static var description = IntentDescription("Any design, with your background and colours.")
    static let group: Int32 = 7
    @Parameter(title: "Design", optionsProvider: ToolsOptions()) var design: Design?
    @Parameter(title: "Background", default: .design) var back: Back
    @Parameter(title: "Text colour", default: .design) var ink: Ink
    @Parameter(title: "Accent colour", default: .design) var accent: Ink
    @Parameter(title: "See-through at", default: .off) var spot: Spot
}
struct ToolsWidget: Widget { var body: some WidgetConfiguration { zujaj("zujaj.tools", ChooseTools.self, "Tools", "Battery, notes, habits, music and shortcuts.") } }

struct HomeBundle: WidgetBundle {
    var body: some Widget {
        AllWidget()
        ClocksWidget()
        DatesWidget()
        IslamicWidget()
        WeatherWidget()
        SportWidget()
        PhotosWidget()
        ToolsWidget()
    }
}
