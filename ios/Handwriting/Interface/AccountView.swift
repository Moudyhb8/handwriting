import SwiftUI

@MainActor
struct AccountPrivacy: View {
    @EnvironmentObject private var account: AccountModel
    static var deviceNotice: String {
        tr("Jedes Konto hat auf diesem Gerät eine eigene Bibliothek. Melde dich auf deinem iPhone und iPad mit demselben Konto an, um gesicherte Handschriften zu verwenden.",
           "Each account has its own library on this device. Sign in with the same account on iPhone and iPad to use your saved handwriting.")
    }

    var body: some View {
        if account.configured {
            Text(tr("Für dein Konto verarbeitet Supabase deine E-Mail-Adresse, dein Passwort und deinen optionalen Anzeigenamen.",
                    "For your account, Supabase processes your email address, password and optional display name."))
        }
        Text(Self.deviceNotice)
        if account.configured {
            Text(tr("Dokumente bleiben auf dem Gerät. Erst wenn du eine Sicherung bestätigst, erhält Supabase den Profilnamen, die Schrifteinstellungen und Zeichenformen, einschließlich eventuell gespeicherter Wörter. Unter „Schriften im Konto“ kannst du die Sicherungen einzeln löschen.",
                    "Documents stay on your device. Supabase receives the profile name, writing settings and letter shapes, including any saved words, only when you confirm a backup. You can delete each backup under Saved handwriting."))
        }
        if let url = account.privacyURL, url.scheme?.lowercased() == "https" {
            Link(tr("Datenschutzerklärung", "Privacy policy"), destination: url)
                .accessibilityIdentifier("account.privacy")
        }
    }
}

@MainActor
struct AccountView: View {
    private enum Page {
        case signIn, signUp, forgot, requestConfirmation
        case overview, name, password, email, deletion
    }

    @EnvironmentObject private var account: AccountModel
    @State private var page: Page = .signIn
    @State private var email = ""
    @State private var displayName = ""
    @State private var current = ""
    @State private var password = ""
    @State private var repeated = ""
    @State private var consent = false
    @State private var confirmingDeletion = false
    @State private var submitting = false

    private var busy: Bool { submitting || account.busy }
    private var needsCheck: Bool { account.hasStoredSession && !account.unlocked && !account.recovery }
    private var address: String { AccountRules.address(email) }
    private var validEmail: Bool { AccountRules.validEmail(address) }
    private var passwordsMatch: Bool { password.utf8.elementsEqual(repeated.utf8) }
    private var samePassword: Bool { !current.isEmpty && password.utf8.elementsEqual(current.utf8) }
    private var validPassword: Bool {
        AccountRules.validPassword(password) && passwordsMatch && !samePassword
    }

    // Only the authenticated state may expose account actions, including after a callback.
    private var activePage: Page {
        switch (account.user, page) {
        case (.some, .name), (.some, .password), (.some, .email), (.some, .deletion): return page
        case (.some, _): return .overview
        case (.none, .signUp), (.none, .forgot), (.none, .requestConfirmation): return page
        case (.none, _): return .signIn
        }
    }

    var body: some View {
        NavigationStack {
            Group {
                if account.configured {
                    Form {
                        if account.recovery {
                            recoveryForm
                        } else if let purpose = account.pending {
                            inbox(purpose)
                        } else if needsCheck {
                            verifySession
                        } else if account.unlocked, let user = account.user {
                            management(user)
                        } else {
                            signInForm
                        }
                    }
                    .scrollDismissesKeyboard(.interactively)
                    .disabled(busy)
                } else {
                    ContentUnavailableView {
                        Label(tr("Anmeldung nicht verfügbar", "Sign-in unavailable"), systemImage: "lock")
                    } description: {
                        Text(tr("Der Kontodienst ist nicht eingerichtet. Handwriting bleibt gesperrt.",
                                "The account service isn't set up. Handwriting remains locked."))
                            .accessibilityIdentifier("account.unconfigured")
                    }
                }
            }
            .navigationTitle(title).navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    if account.pending == nil && !account.recovery && activePage != .signIn && activePage != .overview {
                        Button(tr("Zurück", "Back")) { navigate(.signIn) }.disabled(busy)
                    } else {
                        CloseButton().disabled(busy)
                    }
                }
                if busy { ToolbarItem(placement: .confirmationAction) { ProgressView() } }
            }
            .safeAreaInset(edge: .top) {
                if let message = account.message {
                    HStack {
                        Text(message).font(.subheadline).frame(maxWidth: .infinity, alignment: .leading)
                        Button("OK") { account.clearMessage() }.frame(minWidth: 44, minHeight: 44)
                    }.padding(.horizontal).padding(.vertical, 4).background(.regularMaterial)
                        .accessibilityIdentifier("account.notice")
                }
            }
        }
        .interactiveDismissDisabled(busy)
        .onChange(of: account.user?.id) { _, _ in resetPage() }
        .onChange(of: account.unlocked) { _, unlocked in if !unlocked { resetPage() } }
        .onChange(of: account.pending) { _, _ in resetPage() }
        .onChange(of: account.recovery) { _, _ in resetPage() }
        .onDisappear { clearSecrets() }
    }

    private var title: String {
        if !account.configured { return tr("Online-Konto", "Online account") }
        if account.recovery { return tr("Neues Passwort", "New password") }
        if account.canResume { return tr("Konto prüfen", "Verify account") }
        if account.pending != nil { return tr("Posteingang prüfen", "Check your inbox") }
        if needsCheck { return tr("Sitzung prüfen", "Verify session") }
        switch activePage {
        case .signIn: return tr("Anmelden", "Sign in")
        case .signUp: return tr("Konto erstellen", "Create account")
        case .forgot: return tr("Passwort vergessen", "Forgot password")
        case .requestConfirmation: return tr("E-Mail bestätigen", "Confirm email")
        case .overview: return tr("Mein Konto", "My account")
        case .name: return tr("Anzeigename", "Display name")
        case .password: return tr("Passwort ändern", "Change password")
        case .email: return tr("E-Mail ändern", "Change email")
        case .deletion: return tr("Konto löschen", "Delete account")
        }
    }

    @ViewBuilder private var verifySession: some View {
        Section {
            Text(tr("Verbinde dich mit dem Internet und lass deine Anmeldung erneut prüfen.",
                    "Connect to the internet and try verifying your sign-in again."))
            action(tr("Erneut prüfen", "Try again"), "account.retry") { await account.restore() }
            action(tr("Hier abmelden", "Sign out here"), "account.signOutUnverified") { await account.signOut() }
        }
        privacy
    }

    @ViewBuilder private var signInForm: some View {
        switch activePage {
        case .signUp:
            Section { addressField() }
            newPasswordFields
            Section {
                AccountPrivacy()
                Toggle(tr("Ich habe die Datenschutzhinweise gelesen und möchte ein Online-Konto erstellen.",
                          "I’ve read the privacy information and want to create an online account."), isOn: $consent)
                    .accessibilityIdentifier("account.consent")
            }
            action(title, "account.create", enabled: validEmail && validPassword && consent) {
                await account.signUp(email: address, password: password, name: "")
            }
        case .forgot, .requestConfirmation:
            Section {
                addressField()
            } footer: {
                Text(tr("Wenn die Adresse für diesen Schritt infrage kommt, erhältst du einen Link. Öffne ihn auf diesem Gerät.",
                        "If this address is eligible, you’ll receive a link. Open it on this device."))
            }
            action(tr("Link anfordern", "Request link"), "account.request", enabled: validEmail && account.canResend) {
                if activePage == .forgot { await account.forgot(email: address) }
                else { await account.resendConfirmation(email: address) }
            }
            resendHint
        default:
            Section {
                addressField()
                currentField
                action(title, "account.signIn", enabled: validEmail && !current.isEmpty) {
                    await account.signIn(email: address, password: current)
                }
            } footer: {
                Text(AccountPrivacy.deviceNotice)
            }
            Section {
                Button(tr("Konto erstellen", "Create account")) { navigate(.signUp) }
                    .accessibilityIdentifier("account.signUp")
                Button(tr("Passwort vergessen?", "Forgot password?")) { navigate(.forgot) }
                    .accessibilityIdentifier("account.forgot")
                Button(tr("Bestätigungslink anfordern", "Request confirmation link")) { navigate(.requestConfirmation) }
                    .accessibilityIdentifier("account.confirm")
            }
            privacy
        }
    }

    @ViewBuilder private func inbox(_ purpose: AccountPurpose) -> some View {
        if account.canResume {
            Section {
                Text(tr("Dein Link wurde bereits geöffnet. Sobald du online bist, kannst du die Kontoprüfung abschließen.",
                        "Your link has already been opened. Once you’re online, finish verifying your account."))
                action(tr("Kontoprüfung fortsetzen", "Resume verification"), "account.resume") {
                    await account.restore()
                }
            }
        } else {
            Section {
                if let address = account.pendingEmail { Text(address).font(.headline).privacySensitive() }
                switch purpose {
                case .email:
                    Text(tr("Öffne die Bestätigungslinks für deine bisherige und deine neue E-Mail-Adresse auf diesem Gerät.",
                            "Open the confirmation links for your current and new email addresses on this device."))
                case .confirm:
                    Text(tr("Öffne den neuesten Bestätigungslink auf diesem Gerät. Falls du schon ein Konto hast, kannst du dich direkt anmelden.",
                            "Open the latest confirmation link on this device. If you already have an account, you can sign in directly."))
                case .reset:
                    Text(tr("Falls du eine E-Mail zum Zurücksetzen erhältst, öffne den neuesten Link auf diesem Gerät.",
                            "If you receive a password reset email, open the latest link on this device."))
                }
            }
        }
        Section {
            if purpose != .email && !account.canResume {
                action(tr("Erneut senden", "Send again"), "account.resend", enabled: account.canResend) {
                    if purpose == .confirm { await account.resend() }
                    else if let target = account.pendingEmail { await account.forgot(email: target) }
                }
                resendHint
            }
            action(tr("Anfrage auf diesem Gerät verwerfen", "Discard request on this device"), "account.discard") {
                await account.cancelPending()
            }
        }
    }

    @ViewBuilder private var resendHint: some View {
        if !account.canResend {
            Text(tr("Bitte warte kurz, bevor du einen weiteren Link anforderst.",
                    "Please wait a moment before requesting another link."))
                .font(.footnote).foregroundStyle(.secondary)
        }
    }

    @ViewBuilder private var recoveryForm: some View {
        newPasswordFields
        action(tr("Neues Passwort speichern", "Save new password"), "account.reset", enabled: validPassword) {
            await account.reset(password: password)
        }
        action(tr("Zurücksetzen abbrechen", "Cancel reset"), "account.cancelReset") { await account.signOut() }
    }

    @ViewBuilder private func management(_ user: AccountUser) -> some View {
        switch activePage {
        case .name:
            Section {
                TextField(title, text: $displayName).textInputAutocapitalization(.words)
                    .accessibilityIdentifier("account.name")
            } footer: {
                Text(tr("Optional, bis zu 60 Zeichen. Leer lassen, um den Namen aus dem Konto zu entfernen. Die Begrüßung auf diesem Gerät bleibt gleich.",
                        "Optional, up to 60 characters. Leave blank to remove the name from your account. Your greeting on this device won’t change."))
            }
            action(tr("Speichern", "Save"), "account.saveName",
                   enabled: displayName.unicodeScalars.count <= 60 && displayName != user.displayName) {
                if await account.updateName(displayName) { resetPage() }
            }
        case .password:
            Section { currentField }
            newPasswordFields
            action(title, "account.savePassword", enabled: !current.isEmpty && validPassword) {
                if await account.changePassword(current: current, new: password) { resetPage() }
            }
        case .email:
            Section {
                Text(user.email).privacySensitive()
                addressField(changing: true)
                currentField
            } footer: {
                Text(tr("Du brauchst Zugriff auf beide Postfächer.", "You’ll need access to both inboxes."))
            }
            action(title, "account.saveEmail", enabled: !current.isEmpty && validEmail &&
                   address.caseInsensitiveCompare(user.email) != .orderedSame) {
                await account.changeEmail(current: current, email: address)
            }
        case .deletion:
            deletion(user)
        default:
            overview(user)
        }
    }

    @ViewBuilder private func overview(_ user: AccountUser) -> some View {
        Section {
            if !user.displayName.isEmpty { Text(user.displayName).font(.headline).privacySensitive() }
            Label(user.email, systemImage: "checkmark.seal").privacySensitive()
            Button(tr("Anzeigenamen bearbeiten", "Edit display name")) {
                navigate(.name)
                displayName = user.displayName
            }.accessibilityIdentifier("account.editName")
            Button(tr("E-Mail ändern", "Change email")) { navigate(.email) }
                .accessibilityIdentifier("account.changeEmail")
            Button(tr("Passwort ändern", "Change password")) { navigate(.password) }
                .accessibilityIdentifier("account.changePassword")
        }
        Section {
            action(tr("Andere Geräte abmelden", "Sign out other devices"), "account.signOutOthers") {
                await account.signOutOthers()
            }
            action(tr("Hier abmelden", "Sign out here"), "account.signOut") { await account.signOut() }
        } footer: {
            Text(tr("Auf anderen Geräten kann die bisherige Sitzung noch kurz gültig bleiben.",
                    "Existing sessions on other devices may remain active briefly."))
        }
        Section {
            Button(tr("Konto löschen", "Delete account"), role: .destructive) { navigate(.deletion) }
                .accessibilityIdentifier("account.delete")
        }
        privacy
    }

    @ViewBuilder private func deletion(_ user: AccountUser) -> some View {
        Section {
            Text(user.email).font(.headline).privacySensitive()
            Text(tr("Dein Konto, alle darin gesicherten Handschriften, Online-Einstellungen und zugehörigen Serverdaten werden endgültig gelöscht.",
                    "Your account, all handwriting saved to it, online settings and associated server data will be permanently deleted."))
            Text(tr("Du verlierst dauerhaft den Zugriff auf die lokale Bibliothek dieses Kontos auf allen Geräten. Auch mit derselben E-Mail-Adresse kannst du sie später nicht mehr öffnen.",
                    "You’ll permanently lose access to this account’s local library on every device. Signing up again with the same email address won’t restore access."))
                .fontWeight(.semibold)
            Text(tr("Exportiere vorher wichtige PDFs. Lokale Daten bleiben gesperrt auf dem Gerät. Wenn du sie entfernen möchtest, lösche die Dokumente und Schriften vor der Kontolöschung auf jedem Gerät.",
                    "Export important PDFs first. Local data stays locked on each device. To remove it, delete your documents and handwriting on each device before deleting your account."))
            Text(tr("Exportierte Dateien bleiben erhalten. Bestehende Abos musst du separat im jeweiligen Store kündigen.",
                    "Exported files are kept. Cancel any subscriptions separately in the store where you purchased them."))
            currentField
        }
        Button(title, role: .destructive) { confirmingDeletion = true }
            .disabled(current.isEmpty)
            .accessibilityIdentifier("account.requestDeletion")
            .confirmationDialog(tr("Konto endgültig löschen?", "Permanently delete account?"),
                                isPresented: $confirmingDeletion, titleVisibility: .visible) {
                Button(tr("Endgültig löschen", "Delete permanently"), role: .destructive) {
                    submit {
                        guard account.user?.id == user.id else { return }
                        await account.delete(password: current)
                    }
                }
                Button(tr("Abbrechen", "Cancel"), role: .cancel) {}
            } message: {
                Text(tr("Alle Schriften im Konto werden gelöscht. Du verlierst dauerhaft den Zugang zu den lokalen Dokumenten. Exportiere wichtige PDFs zuerst.",
                        "All handwriting saved to your account will be deleted. You’ll permanently lose access to local documents. Export important PDFs first."))
            }
    }

    private var privacy: some View {
        Section {
            DisclosureGroup(tr("Datenschutz", "Privacy")) { AccountPrivacy() }
        }
    }

    @ViewBuilder private func addressField(changing: Bool = false) -> some View {
        let prompt = changing ? tr("Neue E-Mail-Adresse", "New email address") : tr("E-Mail-Adresse", "Email address")
        TextField(prompt, text: $email)
            .keyboardType(.emailAddress).textContentType(changing ? .emailAddress : .username)
            .textInputAutocapitalization(.never).autocorrectionDisabled().privacySensitive()
            .accessibilityIdentifier("account.email")
        if !address.isEmpty && !validEmail {
            Text(tr("Prüfe deine E-Mail-Adresse.", "Check your email address.")).font(.footnote).foregroundStyle(.red)
        }
    }

    private var currentField: some View {
        SecureField(activePage == .signIn ? tr("Passwort", "Password") : tr("Aktuelles Passwort", "Current password"),
                    text: $current).textContentType(.password).privacySensitive()
            .accessibilityIdentifier("account.currentPassword")
    }

    private var newPasswordFields: some View {
        Section {
            SecureField(tr("Neues Passwort", "New password"), text: $password)
                .textContentType(.newPassword).privacySensitive().accessibilityIdentifier("account.newPassword")
            SecureField(tr("Passwort wiederholen", "Repeat password"), text: $repeated)
                .textContentType(.newPassword).privacySensitive().accessibilityIdentifier("account.repeatPassword")
        } footer: {
            if password.utf8.count > 72 {
                Text(tr("Dein Passwort ist länger als 72 UTF-8-Bytes. Bitte kürze es.",
                        "Your password exceeds 72 UTF-8 bytes. Please shorten it.")).foregroundStyle(.red)
            } else if samePassword {
                Text(tr("Wähle ein anderes Passwort als bisher.", "Choose a different password."))
            } else if !repeated.isEmpty && !passwordsMatch {
                Text(tr("Die Passwörter stimmen nicht überein.", "The passwords don’t match."))
            } else {
                Text(tr("Verwende mindestens 8 Zeichen und höchstens 72 UTF-8-Bytes. Manche Zeichen benötigen mehrere Bytes.",
                        "Use at least 8 characters and at most 72 UTF-8 bytes. Some characters take more than one byte."))
            }
        }
    }

    private func action(_ label: String, _ identifier: String, enabled: Bool = true,
                        perform: @escaping @MainActor () async -> Void) -> some View {
        Button(label) { submit(perform) }
            .disabled(!enabled).accessibilityIdentifier(identifier)
    }

    private func submit(_ operation: @escaping @MainActor () async -> Void) {
        guard !busy else { return }
        submitting = true
        Task { @MainActor in
            defer { clearSecrets(); submitting = false }
            await operation()
        }
    }

    private func navigate(_ next: Page) {
        let previousEmail = email
        resetPage()
        if account.user == nil { email = previousEmail }
        page = next
        account.clearMessage()
    }

    private func resetPage() {
        clearSecrets()
        consent = false
        confirmingDeletion = false
        email = ""
        displayName = ""
        page = .signIn
    }

    private func clearSecrets() {
        current = ""
        password = ""
        repeated = ""
    }
}
