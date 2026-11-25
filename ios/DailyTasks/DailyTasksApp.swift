import SwiftUI

@main
struct DailyTasksApp: App {
    @State private var model = AppModel()
    @AppStorage("themePreference") private var themePreference: ThemePreference = .system

    var body: some Scene {
        WindowGroup {
            RootView()
                .environment(model)
                .preferredColorScheme(themePreference.colorScheme)
        }
    }
}

struct RootView: View {
    @Environment(AppModel.self) private var model
    @AppStorage("onboarded") private var onboarded = false

    var body: some View {
        ZStack(alignment: .bottom) {
            if onboarded {
                TodayView()
                    .transition(.opacity)
            } else {
                WelcomeView {
                    withAnimation(.easeInOut(duration: 0.35)) { onboarded = true }
                }
                .transition(.opacity)
            }
        }
        .overlay(alignment: .bottom) {
            if let toast = model.toast {
                ToastView(toast: toast)
                    .padding(.horizontal, 16)
                    .padding(.bottom, 84)
                    .transition(.move(edge: .bottom).combined(with: .opacity))
            }
        }
    }
}

/// Floating message with an optional action (Undo / View), shown above the bottom controls.
struct ToastView: View {
    @Environment(AppModel.self) private var model
    let toast: Toast

    var body: some View {
        HStack(spacing: 8) {
            Text(toast.message)
                .font(.subheadline.weight(.medium))
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.leading, 6)
            if let title = toast.actionTitle {
                Button(title) { model.performToastAction() }
                    .font(.subheadline.weight(.semibold))
                    .buttonStyle(.bordered)
                    .buttonBorderShape(.capsule)
            }
            Button {
                model.dismissToast()
            } label: {
                // 44 × 44 pt touch target (HIG minimum); the glyph stays small.
                Image(systemName: "xmark")
                    .font(.footnote.weight(.bold))
                    .frame(width: 44, height: 44)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .foregroundStyle(Palette.secondaryText)
            .accessibilityLabel("Dismiss")
        }
        .padding(.vertical, 4)
        .padding(.horizontal, 10)
        .frame(minHeight: 52)
        .background(.regularMaterial, in: Capsule())
        .shadow(color: .black.opacity(0.12), radius: 12, y: 4)
    }
}

/// Filled, full-width capsule in the brand tint. Text colour is set per appearance for 4.5:1 contrast.
struct ProminentButtonStyle: ButtonStyle {
    var soft = false
    var fullWidth = true

    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(.headline)
            .multilineTextAlignment(.center)
            .padding(.vertical, 15)
            .padding(.horizontal, 20)
            .frame(maxWidth: fullWidth ? .infinity : nil, minHeight: 52)
            .foregroundStyle(soft ? Palette.accent : Palette.onAccent)
            .background(soft ? Palette.accentSoft : Palette.accent, in: Capsule())
            .opacity(configuration.isPressed ? 0.8 : 1)
            .contentShape(Capsule())
    }
}
