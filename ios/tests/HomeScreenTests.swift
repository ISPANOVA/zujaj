import XCTest

/// Puts real widgets on the simulator's Home Screen and photographs them.
final class HomeScreenTests: XCTestCase {
    func shot(_ n: String) { let a = XCTAttachment(screenshot: XCUIScreen.main.screenshot()); a.name = n; a.lifetime = .keepAlways; add(a) }

    func testScreens() {
        let app = XCUIApplication()
        for (n, open) in [("home", ""), ("cat", "cat:PRAYER"), ("editor", "style:prayer_hub"), ("sets", "sets"), ("walls", "wallpapers"), ("settings", "settings"), ("tutorial", "tutorial")] {
            app.launchEnvironment = ["ZUJAJ_TEST": "1", "ZUJAJ_LANG": "ar", "ZUJAJ_SKIP": "1", "ZUJAJ_OPEN": open]
            app.launch(); sleep(n == "home" ? 9 : 7); shot("app_" + n)
            if n == "editor" {
                app.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.917)).tap(); sleep(3); shot("app_saved")
            }
        }
        app.launchEnvironment = ["ZUJAJ_TEST": "1", "ZUJAJ_LANG": "en"]
        app.launch(); sleep(6); shot("app_first")
    }

    func testWidgets() {
        let app = XCUIApplication()
        app.launchEnvironment = ["ZUJAJ_TEST": "1", "ZUJAJ_LANG": "ar", "ZUJAJ_SKIP": "1", "ZUJAJ_SEED": "clock_classic,prayer_hub,match_hub,digital_neon,sig_beads"]
        app.launch(); sleep(6)
        XCUIDevice.shared.press(.home); sleep(2)
        let sb = XCUIApplication(bundleIdentifier: "com.apple.springboard")
        shot("sb_start")
        for page in 0..<3 {
            sb.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.72)).press(forDuration: 2.5); sleep(2)
            if page == 0 { shot("sb_jiggle"); print(sb.debugDescription.prefix(6000)) }
            let edit = sb.buttons["Edit"]; if edit.waitForExistence(timeout: 4) { edit.tap(); sleep(1) }
            let add = sb.buttons["Add Widget"]; if add.waitForExistence(timeout: 4) { add.tap() }
            sleep(2)
            let search = sb.searchFields.firstMatch; if search.waitForExistence(timeout: 6) { search.tap(); search.typeText("Zujaj") }
            sleep(3); if sb.buttons["Continue"].exists { sb.buttons["Continue"].tap(); sleep(1) }; if page == 0 { shot("sb_gallery"); print("GALLERY", sb.debugDescription.prefix(9000)) }
            sb.coordinate(withNormalizedOffset: CGVector(dx: 0.35, dy: 0.291)).tap()
            sleep(6)
            for _ in 0..<page { sb.swipeLeft(); sleep(2) }
            shot("sb_pick_\(page)")
            let ok = sb.buttons.matching(NSPredicate(format: "label CONTAINS[c] 'Add Widget'")).firstMatch; if ok.waitForExistence(timeout: 5) { ok.tap() }
            sleep(3)
            let done = sb.buttons["Done"]; if done.waitForExistence(timeout: 3) { done.tap() }
            sleep(14); shot("sb_home_\(page)")
        }
        sleep(75); shot("sb_home_minute_later")
        // press the beads (small widget) three times
        let w = sb.descendants(matching: .any).matching(NSPredicate(format: "label CONTAINS 'المسبحة'")).firstMatch
        print("HOME", sb.debugDescription.prefix(9000))
        print("BEADS", w.exists, w.frame)
        if w.exists { for _ in 0..<3 { w.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5)).tap(); sleep(3) } }
        shot("sb_after_taps")
    }
}
