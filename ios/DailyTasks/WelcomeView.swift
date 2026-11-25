import SwiftUI

struct WelcomeView: View {
    let onStart: () -> Void
    @State private var hello = UUID()
    @Environment(\.colorScheme) private var colorScheme

    /// Two translucent tint circles, so the inner one reads as a deeper disc inside a ring (as on the web).
    private var stage: Color { Palette.accent.opacity(colorScheme == .dark ? 0.16 : 0.12) }

    var body: some View {
        GeometryReader { proxy in
            ScrollView {
                VStack(spacing: 0) {
                    Spacer(minLength: 24)
                    ZStack {
                        Circle().fill(stage)
                        Circle().fill(stage).padding(30)
                        TallyView(mood: .welcome, size: 170, celebrate: hello)
                    }
                    .frame(width: 248, height: 248)
                    .accessibilityElement()
                    .accessibilityLabel("Tally, a smiling notecard, waving hello")
                    .accessibilityAddTraits(.isImage)
                    Spacer(minLength: 24)
                    VStack(spacing: 10) {
                        Text("Daily Tasks")
                            .font(.subheadline.weight(.semibold))
                            .foregroundStyle(Palette.accent)
                        Text("Make room for what matters.")
                            .font(.largeTitle.bold())
                            .multilineTextAlignment(.center)
                            .accessibilityAddTraits(.isHeader)
                        Text("A little more clarity, one task at a time.")
                            .foregroundStyle(Palette.secondaryText)
                            .multilineTextAlignment(.center)
                    }
                    .padding(.horizontal, 32)
                    .padding(.top, 8)
                    .padding(.bottom, 32)
                    Button("Get Started", action: onStart)
                        .buttonStyle(ProminentButtonStyle())
                        .padding(.horizontal, 24)
                        .padding(.bottom, 40)
                }
                .frame(maxWidth: .infinity, minHeight: proxy.size.height)
            }
        }
        // White in light mode, the grouped cell colour (#1C1C1E) in dark, as on the web.
        .background(Color(.secondarySystemGroupedBackground))
    }
}
