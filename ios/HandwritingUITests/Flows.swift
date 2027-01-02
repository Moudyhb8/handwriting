import XCTest

final class Flows: XCTestCase {
    override func setUpWithError() throws { continueAfterFailure = false }

    @MainActor private func locked(_ language: String, previousHome: Bool = false) -> XCUIApplication {
        let app = XCUIApplication()
        // The isolated target has no account server. Historical onboarding flags grant no rights.
        app.launchEnvironment["HW_UI_FIXTURE"] = previousHome ? "home" : "welcome"
        app.launchArguments = ["-appLanguage", language, "-seenWelcome", previousHome ? "YES" : "NO"]
        app.launch()
        XCTAssertTrue(app.staticTexts["welcome.unconfigured"].waitForExistence(timeout: 10))
        assertLocked(app)
        return app
    }

    @MainActor private func assertLocked(_ app: XCUIApplication) {
        for key in ["welcome.start", "welcome.example", "account.guest", "home.pdf", "home.homework",
                    "home.documents", "home.personal", "home.setup", "home.profiles", "setup.notes", "setup.template",
                    "setup.save", "setup.filled", "home.example", "example.export", "editor.export",
                    "home.inkLibrary", "inkLibrary.save", "inkLibrary.restore", "inkLibrary.delete"] {
            XCTAssertFalse(app.buttons[key].exists, key)
        }
        XCTAssertFalse(app.otherElements["editor.preview"].exists)
    }

    @MainActor func testGermanLaunchRequiresAccount() {
        let app = locked("de")
        keep(app, "DE Kontodienst fehlt")
        let disclosure = app.descendants(matching: .any)["welcome.privacy"].firstMatch
        XCTAssertTrue(disclosure.waitForExistence(timeout: 5))
        disclosure.tap()
        assertLocked(app)
        keep(app, "DE Datenschutzhinweis")
    }

    @MainActor func testOldHomeFlagDoesNotUnlockStudio() {
        let app = locked("en", previousHome: true)
        keep(app, "EN Locked after upgrade")
        let disclosure = app.descendants(matching: .any)["welcome.privacy"].firstMatch
        XCTAssertTrue(disclosure.waitForExistence(timeout: 5))
        disclosure.tap()
        assertLocked(app)
        keep(app, "EN Privacy notice")
    }

    @MainActor func testForegroundRequiresAccount() {
        let app = locked("en")
        XCUIDevice.shared.press(.home)
        app.activate()
        XCTAssertTrue(app.staticTexts["welcome.unconfigured"].waitForExistence(timeout: 10))
        assertLocked(app)
    }

    @MainActor func testPrivacyRemainsReachableWithLargeText() {
        let app = XCUIApplication()
        app.launchEnvironment["HW_UI_FIXTURE"] = "welcome"
        app.launchArguments = ["-appLanguage", "de", "-UIPreferredContentSizeCategoryName", "UICTContentSizeCategoryAccessibilityXXL"]
        app.launch()
        XCTAssertTrue(app.staticTexts["welcome.unconfigured"].waitForExistence(timeout: 10))
        let privacy = app.descendants(matching: .any)["welcome.privacy"].firstMatch
        XCTAssertTrue(privacy.waitForExistence(timeout: 5))
        for _ in 0..<4 where !privacy.isHittable { app.swipeUp() }
        XCTAssertTrue(privacy.isHittable)
        XCTAssertGreaterThanOrEqual(privacy.frame.height, 44)
        privacy.tap()
        assertLocked(app)
        keep(app, "DE Datenschutz mit großer Schrift")
    }

    @MainActor private func keep(_ app: XCUIApplication, _ name: String) {
        let attachment = XCTAttachment(data: app.screenshot().pngRepresentation, uniformTypeIdentifier: "public.png")
        attachment.name = name + ".png"
        attachment.lifetime = .keepAlways
        add(attachment)
    }
}
