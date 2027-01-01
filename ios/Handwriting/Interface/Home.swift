import UniformTypeIdentifiers
import SwiftUI
import LocalAuthentication

@MainActor
struct WelcomeView: View {
    @EnvironmentObject private var account: AccountModel
    @Environment(\.colorScheme) private var colors
    @Environment(\.dynamicTypeSize) private var type
    private var needsCheck: Bool { account.hasStoredSession && !account.unlocked && !account.recovery }

    var body: some View {
        let wash = colors == .dark ? [0x101426, 0x252945, 0x101118] : [0xf8faff, 0xe6ebff, 0xffffff]
        GeometryReader { geo in
            let compact = geo.size.height < 560 || type.isAccessibilitySize
            ScrollView {
                VStack(spacing: compact ? 14 : 24) {
                    Brand(compact: type.isAccessibilitySize)
                    VStack(spacing: 16) {
                        if !compact {
                            Image(systemName: "lock.fill").font(.largeTitle)
                                .foregroundStyle(Color.hwAccent).frame(width: 76, height: 76)
                                .background(Color.hwAccent.opacity(0.10), in: Circle()).accessibilityHidden(true)
                        }
                        Text(heading).font(.title.bold()).accessibilityAddTraits(.isHeader)
                        if account.configured {
                            Text(instructions).foregroundStyle(Color.hwMuted)
                            access
                        } else {
                            Text(tr("In dieser Version ist der Kontodienst nicht eingerichtet. Handwriting bleibt gesperrt.",
                                    "The account service isn't set up in this version. Handwriting remains locked."))
                                .foregroundStyle(Color.hwMuted).accessibilityIdentifier("welcome.unconfigured")
                        }
                    }
                    .multilineTextAlignment(.center).fixedSize(horizontal: false, vertical: true)
                    .padding(geo.size.width < 360 ? 16 : 24).frame(maxWidth: .infinity)
                    .background(Color.card, in: RoundedRectangle(cornerRadius: 28))
                    DisclosureGroup {
                        VStack(alignment: .leading, spacing: 12) { AccountPrivacy() }
                            .font(.subheadline).padding(.vertical, 8)
                    } label: {
                        Label(tr("Datenschutz", "Privacy"), systemImage: "hand.raised").frame(minHeight: 44)
                    }
                    .accessibilityIdentifier("welcome.privacy").padding(.horizontal, 8)
                }.padding(geo.size.width < 360 ? 14 : 22).frame(maxWidth: 500, minHeight: geo.size.height)
                    .frame(maxWidth: .infinity)
            }
        }.background(LinearGradient(colors: wash.map { Color(rgb: $0) }, startPoint: .top, endPoint: .bottom).ignoresSafeArea())
    }

    private var heading: String {
        if !account.configured { return tr("Anmeldung nicht verfügbar", "Sign-in unavailable") }
        if account.recovery { return tr("Neues Passwort wählen", "Choose a new password") }
        if account.canResume || needsCheck { return tr("Konto prüfen", "Verify account") }
        if account.pending != nil { return tr("Posteingang prüfen", "Check your inbox") }
        return tr("Deine PDFs in deiner Handschrift", "Your PDFs in your handwriting")
    }

    private var instructions: String {
        if account.recovery {
            return tr("Lege ein neues Passwort fest und melde dich danach an.",
                      "Set a new password, then sign in.")
        }
        if needsCheck || account.canResume {
            return tr("Verbinde dich mit dem Internet, um dein Konto zu bestätigen und Handwriting zu öffnen.",
                      "Connect to the internet to verify your account and open Handwriting.")
        }
        if account.pending != nil {
            return tr("Öffne den neuesten Link aus deiner E-Mail auf diesem Gerät.",
                      "Open the latest email link on this device.")
        }
        return tr("Dein bestätigtes Konto öffnet deine persönliche Bibliothek. Damit kannst du eine Handschrift auf dem iPad sichern und auf dem iPhone verwenden.",
                  "Your verified account opens your private library. Save your handwriting on iPad and use it on iPhone.")
    }

    @ViewBuilder private var access: some View {
        if account.busy {
            ProgressView(tr("Konto wird geprüft …", "Checking account…"))
        } else {
            if let message = account.message {
                Text(message).font(.subheadline).foregroundStyle(Color.hwMuted)
            }
            if needsCheck {
                Button(tr("Erneut prüfen", "Try again")) { Task { await account.restore() } }
                    .buttonStyle(PrimaryButton()).accessibilityIdentifier("welcome.retry")
                Button(tr("Hier abmelden", "Sign out here")) { Task { await account.signOut() } }
                    .buttonStyle(SecondaryButton()).accessibilityIdentifier("welcome.signOut")
            }
            if !needsCheck && account.pending == nil && !account.recovery {
                Button(tr("Konto erstellen", "Create account")) {
                    account.registering = true
                    account.presented = true
                }.buttonStyle(PrimaryButton())
                Button(tr("Ich habe schon ein Konto – Anmelden", "I already have an account – Sign in")) {
                    account.registering = false
                    account.presented = true
                }.buttonStyle(SecondaryButton()).accessibilityIdentifier("welcome.account")
            } else if !needsCheck || account.pending != nil {
                Button(accountAction) { account.presented = true }
                    .buttonStyle(PrimaryButton()).accessibilityIdentifier("welcome.account")
            }
        }
    }

    private var accountAction: String {
        if account.recovery { return tr("Passwort zurücksetzen", "Reset password") }
        if account.canResume { return tr("Kontoprüfung fortsetzen", "Resume verification") }
        if account.pending != nil { return tr("Anfrage verwalten", "Manage request") }
        return tr("Anmelden oder Konto erstellen", "Sign in or create an account")
    }
}

struct HomeView: View {
    let example: () -> Void
    let personal: () -> Void
    let profiles: () -> Void
    let inkLibrary: () -> Void
    let documents: () -> Void
    let homework: () -> Void
    let typed: () -> Void
    let open: (Notebook) -> Void
    @EnvironmentObject private var studio: Studio
    @EnvironmentObject private var account: AccountModel
    @Environment(\.colorScheme) private var colors
    @Environment(\.dynamicTypeSize) private var type
    private var archive: Archive { studio.archive }

    var body: some View {
        GeometryReader { geo in
            let wide = geo.size.width >= 700 && !type.isAccessibilitySize
            let compact = geo.size.height < 540 || type >= .xxxLarge
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    HStack {
                        Brand(compact: geo.size.width < 345 || type >= .xxLarge)
                        Spacer()
                        Button(action: documents) { Image(systemName: "folder").roundIcon() }
                            .accessibilityLabel(tr("Meine Dokumente", "My documents")).accessibilityIdentifier("home.documents")
                        Button(action: personal) {
                            if archive.name.isEmpty { Image(systemName: "person").roundIcon() }
                            else { Text(archive.name.prefix(1).uppercased()).roundIcon() }
                        }.accessibilityLabel(tr("Mein Profil", "My profile")).accessibilityIdentifier("home.personal")
                    }
                    if !archive.name.isEmpty && !compact {
                        Text(tr("Hallo, ", "Hi, ") + archive.name).font(.title2.bold()).lineLimit(2)
                    }
                    let intro = account.index?.intro == 0
                    if intro {
                        Text(tr("Beispiele mit einer Musterschrift", "Examples using sample handwriting"))
                            .foregroundStyle(Color.hwMuted)
                    } else if let profile = archive.active, profile.ready {
                        Button(action: profiles) {
                            OptionRow(symbol: "signature", title: tr("Meine Handschrift", "My handwriting"), detail: profile.name)
                        }.buttonStyle(.plain)
                        if !compact { SampleCard(profile: profile) }
                    } else {
                        Button(action: typed) {
                            Label(archive.active == nil ? tr("Handschrift anlegen","Set up handwriting") :
                                  tr("Handschrift fertigstellen","Finish handwriting setup"), systemImage: "signature")
                        }.buttonStyle(PrimaryButton())
                        Text(tr("Deine Handschrift und deine Dokumente werden in deinem Konto gespeichert. So kannst du auf deinen anderen Geräten weiterarbeiten.",
                                "Your handwriting and documents are saved to your account so you can continue on your other devices."))
                            .font(.subheadline).foregroundStyle(Color.hwMuted)
                    }
                    if wide {
                        HStack(alignment: .top, spacing: 20) { route(true, intro); route(false, intro) }
                    } else {
                        route(true, intro)
                        route(false, intro)
                    }
                    if intro {
                        Button(tr("Weiter","Continue"), action: account.completeIntro).buttonStyle(PrimaryButton())
                        Button(tr("Überspringen","Skip"), action: account.completeIntro).buttonStyle(SecondaryButton())
                    } else { otherActions }
                }.padding(.horizontal, geo.size.width < 360 ? 14 : 20).padding(.vertical, 12)
                    .frame(maxWidth: wide ? 1024 : 600).frame(maxWidth: .infinity)
            }
        }.background((colors == .dark ? Color(rgb: 0x101118) : Color(rgb: 0xf5f6fb)).ignoresSafeArea())
    }

    private func route(_ solve: Bool, _ intro: Bool) -> some View {
        Button {
            if intro { account.completeIntro() }
            if solve { homework() } else { typed() }
        } label: {
            VStack(alignment: .leading, spacing: 14) {
                Label(solve ? tr("Aufgaben lösen","Solve homework") : tr("PDF umwandeln","Convert a PDF"),
                      systemImage: solve ? "function" : "doc.text")
                    .font(.title2.bold())
                Text(solve
                     ? tr("Lade dein Aufgabenblatt hoch. Die KI erklärt den Lösungsweg und du bekommst eine PDF in deiner Handschrift.",
                          "Upload a worksheet. AI explains the steps and you get a PDF in your handwriting.")
                     : tr("Verwandle getippten oder handgeschriebenen Text aus einer PDF in deine eigene Handschrift.",
                          "Turn typed or handwritten text in a PDF into your own handwriting."))
                if intro {
                    Text(solve ? tr("2x + 4 = 10   also x = 3", "2x + 4 = 10   so x = 3") : tr("Heute ist es sonnig.", "Today is sunny."))
                        .font(.custom("Noteworthy", size: 23)).padding().frame(maxWidth: .infinity)
                        .background(Color.card, in: RoundedRectangle(cornerRadius: 12))
                }
            }.multilineTextAlignment(.leading).padding(20).frame(maxWidth: .infinity, alignment: .leading)
                .background(solve ? Color.hwAccent.opacity(0.12) : Color.card, in: RoundedRectangle(cornerRadius: 22))
        }.buttonStyle(.plain).accessibilityIdentifier(solve ? "home.homework" : "home.pdf")
    }

    private var otherActions: some View {
        VStack(alignment: .leading, spacing: 16) {
            Button(tr("Meine Dokumente","My documents"), action: documents).frame(maxWidth: .infinity, minHeight: 48)
            if !archive.notebooks.isEmpty {
                Text(tr("Zuletzt bearbeitet", "Recently edited")).font(.title2.bold()).accessibilityAddTraits(.isHeader)
                ForEach(archive.recent.prefix(3)) { book in
                    Button { open(book) } label: {
                        BookRow(book: book).padding(14).background(Color.card, in: RoundedRectangle(cornerRadius: 20))
                    }.buttonStyle(.plain)
                }
                if archive.notebooks.count > 3 {
                    Button(tr("Alle Dokumente", "All documents") + " (\(archive.notebooks.count))", action: documents)
                        .frame(maxWidth: .infinity, minHeight: 48)
                }
            }
        }.frame(maxWidth: .infinity)
    }
}

private extension View {
    func roundIcon() -> some View {
        self.font(.title3).foregroundStyle(Color.primary).frame(width: 42, height: 42)
            .background(Color.card, in: Circle()).frame(width: 48, height: 48).contentShape(Rectangle())
    }
}

struct OptionRow: View {
    let symbol: String
    let title: String
    let detail: String
    var body: some View {
        HStack(spacing: 12) {
            Image(systemName: symbol).font(.title3).foregroundStyle(Color.hwAccent)
                .frame(width: 42, height: 42).background(Color.hwAccent.opacity(0.10), in: RoundedRectangle(cornerRadius: 14))
            VStack(alignment: .leading, spacing: 4) {
                Text(title).font(.headline).foregroundStyle(.primary)
                Text(detail).font(.subheadline).foregroundStyle(Color.hwMuted)
            }.frame(maxWidth: .infinity, alignment: .leading)
            Image(systemName: "chevron.right").foregroundStyle(Color.hwMuted).font(.footnote.weight(.semibold))
        }.frame(minHeight: 48).contentShape(Rectangle())
    }
}

struct ExampleView: View {
    @EnvironmentObject private var studio: Studio
    @State private var bytes: Data?
    @State private var exporting = false
    @State private var message: String?
    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    Text(tr("Getippter Text", "Typed text")).foregroundStyle(Color.hwMuted)
                    Text(tr("Am See ist es still.\nDer Mond geht auf.", "The lake is still.\nThe moon is rising.")).font(.headline)
                    Divider()
                    Text(tr("Beispielschrift", "Sample handwriting")).foregroundStyle(Color.hwMuted)
                    if let bytes {
                        PDFPreview(data: bytes, interactive: false).frame(maxWidth: .infinity).frame(height: 130)
                            .accessibilityIdentifier("example.preview")
                    } else { ProgressView() }
                    Text(tr("Für deine eigene Schrift verwendest du eine ausgefüllte Vorlage oder Notizen.",
                            "Import a completed template or your own notes to use your letter shapes in a PDF."))
                    Button(tr("PDF speichern", "Save PDF")) { if studio.access.valid { exporting = true } }
                        .buttonStyle(PrimaryButton()).disabled(bytes == nil).accessibilityIdentifier("example.export")
                }.padding(22).frame(maxWidth: 550).frame(maxWidth: .infinity)
            }.navigationTitle(tr("Vorher und nachher", "Before and after")).navigationBarTitleDisplayMode(.inline)
                .toolbar { ToolbarItem(placement: .cancellationAction) { CloseButton() } }
        }.task {
            let access = studio.access
            do {
                let result = try await Task.detached { try WritingEngine.sample(access: access, profile: InkProfile(name: "Handwriting")) }.value
                if access.valid && !Task.isCancelled { bytes = result }
            }
            catch { message = error.localizedDescription }
        }.fileExporter(isPresented: $exporting, document: bytes.map { PDFFile($0, access: studio.access) },
                       contentType: .pdf, defaultFilename: "Handwriting") { result in
            switch result {
            case .success: message = tr("PDF gespeichert", "PDF saved")
            case .failure(let error): message = error.localizedDescription
            }
        }.problem($message)
    }
}

@MainActor
struct PersonalView: View {
    @EnvironmentObject private var studio: Studio
    @EnvironmentObject private var account: AccountModel
    @AppStorage("appLanguage") private var language = ""
    @State private var name = ""
    @State private var message: String?
    @State private var saving = false
    var body: some View {
        NavigationStack {
            Form {
                Section {
                    Button { account.presented = true } label: {
                        OptionRow(symbol: "person.crop.circle", title: tr("Online-Konto", "Online account"),
                                  detail: accountDetail)
                    }.buttonStyle(.plain).accessibilityIdentifier("personal.account")
                }
                Section {
                    TextField(tr("Name auf diesem Gerät", "Name on this device"), text: $name)
                        .textInputAutocapitalization(.words).onChange(of: name) { _, value in name = String(value.prefix(30)) }
                    Button(tr("Namen speichern", "Save name")) { save(name.trimmingCharacters(in: .whitespaces)) }
                        .disabled(saving || name.trimmingCharacters(in: .whitespaces).isEmpty || name == studio.archive.name)
                    if !studio.archive.name.isEmpty {
                        Button(tr("Namen entfernen", "Remove name"), role: .destructive) { save("") }.disabled(saving)
                    }
                } footer: {
                    Text(tr("Der Name erscheint nur auf diesem Gerät. Er schützt deine Dateien nicht.",
                            "This name only appears on this device. It doesn’t lock your files."))
                }
                Picker(tr("App-Sprache", "App language"), selection: $language) {
                    Text(tr("Gerätesprache", "Device language")).tag("")
                    Text("Deutsch").tag("de")
                    Text("English").tag("en")
                }
                Section {
                    DisclosureGroup(tr("Datenschutz", "Privacy")) {
                        Text(tr("Profile und Textlösungen werden mit deinem Konto abgeglichen. PDFs mit Originalhintergrund bleiben derzeit auf diesem Gerät. Nur nach deiner Bestätigung werden ausgewählte Seiten an OpenAI gesendet.",
                                "Profiles and text solutions sync with your account. PDFs with original backgrounds currently stay on this device. Selected pages are sent to OpenAI only after your confirmation."))
                        AccountPrivacy()
                    }
                }
            }.navigationTitle(tr("Mein Profil", "My profile"))
                .toolbar { ToolbarItem(placement: .cancellationAction) { CloseButton() } }
        }.onAppear { name = studio.archive.name }.problem($message)
            .sheet(isPresented: $account.presented) { AccountView() }
    }

    private var accountDetail: String {
        if !account.configured { return tr("Kontodienst nicht eingerichtet", "Account service unavailable") }
        if account.recovery { return tr("Neues Passwort wählen", "Choose a new password") }
        if account.canResume { return tr("Kontoprüfung fortsetzen", "Resume verification") }
        if account.pending != nil { return tr("E-Mail prüfen", "Check your email") }
        if account.user != nil { return tr("Mein Konto verwalten", "Manage my account") }
        return tr("Anmelden oder Konto erstellen", "Sign in or create an account")
    }

    private func save(_ value: String) {
        saving = true
        Task {
            defer { saving = false }
            do {
                let context = LAContext()
                if context.canEvaluatePolicy(.deviceOwnerAuthentication, error: nil) {
                    guard try await context.evaluatePolicy(.deviceOwnerAuthentication,
                          localizedReason: tr("Namen ändern", "Change display name")) else { return }
                }
                try await studio.save(.name(value))
                name = studio.archive.name
            } catch { message = error.localizedDescription }
        }
    }
}
