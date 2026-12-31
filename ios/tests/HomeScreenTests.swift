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
        app.launchEnvironment = ["ZUJAJ_TEST": "1", "ZUJAJ_LANG": "ar", "ZUJAJ_SKIP": "1", "ZUJAJ_PRO": "1", "ZUJAJ_SEED": "clock_classic,prayer_hub,match_hub,digital_neon,sig_beads"]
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
            if page == 0 { // the beads are the small widget now in the corner: three presses count three
                for _ in 0..<3 { sb.coordinate(withNormalizedOffset: CGVector(dx: 0.2, dy: 0.2)).tap(); sleep(4) }
                shot("sb_pressed")
            }
        }
        // choose another design in the widget itself
        sb.coordinate(withNormalizedOffset: CGVector(dx: 0.3, dy: 0.2)).press(forDuration: 1.6); sleep(2); shot("sb_menu")
        let ed = sb.buttons.matching(NSPredicate(format: "label CONTAINS[c] 'Edit Widget'")).firstMatch
        if ed.waitForExistence(timeout: 4) {
            ed.tap(); sleep(4); shot("sb_edit"); print("EDIT", sb.debugDescription.prefix(9000))
            sb.coordinate(withNormalizedOffset: CGVector(dx: 0.8, dy: 0.478)).tap(); sleep(10); shot("sb_designs"); print("DESIGNS", sb.debugDescription.prefix(12000))
            sb.swipeUp(); sleep(3); shot("sb_designs_more")
            sb.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.6)).tap(); sleep(3); shot("sb_chosen")
            sb.coordinate(withNormalizedOffset: CGVector(dx: 0.8, dy: 0.538)).tap(); sleep(3); shot("sb_backs")
            sb.coordinate(withNormalizedOffset: CGVector(dx: 0.4, dy: 0.347)).tap(); sleep(2); shot("sb_back_navy")
            sb.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.95)).tap(); sleep(40); shot("sb_changed")
        }
        XCUIDevice.shared.press(.home); sleep(2); XCUIDevice.shared.press(.home); sleep(3)
        shot("sb_after_edit")
    }

    func testGallery() {
        let sb = XCUIApplication(bundleIdentifier: "com.apple.springboard")
        let app = XCUIApplication()
        app.launchEnvironment = ["ZUJAJ_TEST": "1", "ZUJAJ_LANG": "ar", "ZUJAJ_SKIP": "1", "ZUJAJ_PRO": "1"]
        app.launch(); sleep(5); app.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.737)).tap(); sleep(2)
        app.launchEnvironment["ZUJAJ_SEED"] = "clock_classic,digital_neon,prayer_hub"; app.launch(); sleep(9); app.coordinate(withNormalizedOffset: CGVector(dx: 0.35, dy: 0.911)).tap(); sleep(3); shot("app_mine_seeded")
        XCUIDevice.shared.press(.home); sleep(2)
        sb.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.72)).press(forDuration: 2.5); sleep(2)
        let edit = sb.buttons["Edit"]; if edit.waitForExistence(timeout: 4) { edit.tap(); sleep(1) }
        let add = sb.buttons["Add Widget"]; if add.waitForExistence(timeout: 4) { add.tap() }
        sleep(2)
        let search = sb.searchFields.firstMatch; if search.waitForExistence(timeout: 6) { search.tap(); search.typeText("Zujaj") }
        sleep(3); sb.coordinate(withNormalizedOffset: CGVector(dx: 0.35, dy: 0.291)).tap(); sleep(6)
        for k in 0..<24 { if k % 3 == 1 || k == 0 { sleep(3); shot("sb_kind_\(k)") }; sb.swipeLeft(); usleep(900_000) }
        XCUIDevice.shared.press(.home); sleep(2)
    }

    func testPanel() {
        let app = XCUIApplication()
        app.launchEnvironment = ["ZUJAJ_TEST": "1", "ZUJAJ_LANG": "ar", "ZUJAJ_SKIP": "1", "ZUJAJ_OPEN": "settings"]
        app.launch(); sleep(8)
        for _ in 0..<9 { app.swipeUp(); usleep(700_000) }
        sleep(2); shot("ap_bottom"); print("PANEL", app.debugDescription.suffix(5000))
        let v = app.descendants(matching: .any).matching(NSPredicate(format: "label CONTAINS 'by SMRH'")).firstMatch
        if v.exists { let c = v.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5)); for _ in 0..<7 { c.tap() } }
        sleep(3); shot("ap_gate")
        app.coordinate(withNormalizedOffset: CGVector(dx: 0.6, dy: 0.488)).tap(); sleep(3); app.typeText("not the password\n"); sleep(2); shot("ap_wrong")
    }

    func testLock() {
        let sb = XCUIApplication(bundleIdentifier: "com.apple.springboard")
        let app = XCUIApplication()
        app.launchEnvironment = ["ZUJAJ_TEST": "1", "ZUJAJ_LANG": "ar", "ZUJAJ_SKIP": "1", "ZUJAJ_PRO": "1"]
        app.launch(); sleep(5)
        let lock = NSSelectorFromString("pressLockButton")
        XCUIDevice.shared.perform(lock); sleep(2); XCUIDevice.shared.perform(lock); sleep(2); shot("lk_start")
        sb.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5)).press(forDuration: 2.2); sleep(4); shot("lk_hold")
        let poster = XCUIApplication(bundleIdentifier: "com.apple.PosterBoard")
        sb.coordinate(withNormalizedOffset: CGVector(dx: 0.49, dy: 0.93)).tap(); sleep(5); shot("lk_custom")
        print("POSTER", poster.debugDescription.prefix(9000)); print("LOCK", sb.debugDescription.prefix(9000))
        func find(_ t: String) -> XCUIElement? {
            for a in [poster, sb] { let q = a.descendants(matching: .any).matching(NSPredicate(format: "label CONTAINS[c] %@", t)).firstMatch; if q.exists { return q } }
            return nil
        }
        sb.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.789)).tap()
        sleep(4); shot("lk_widgets"); print("SHEET", poster.debugDescription.prefix(12000))
        // Apple's own, to compare
        if let c = find("Batteries") { c.tap(); sleep(12); shot("lk_apple"); sb.coordinate(withNormalizedOffset: CGVector(dx: 0.9, dy: 0.48)).tap(); sleep(3) }
        sb.swipeUp(); sleep(2); shot("lk_widgets_up")
        if let z = find("Zujaj") {
            z.tap(); sleep(25); shot("lk_kinds")
            sb.coordinate(withNormalizedOffset: CGVector(dx: 0.6, dy: 0.7)).tap(); sleep(3)
            sb.coordinate(withNormalizedOffset: CGVector(dx: 0.24, dy: 0.7)).tap(); sleep(3); shot("lk_added")
        }
    }
}
