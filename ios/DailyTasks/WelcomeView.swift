import SwiftUI

struct WelcomeView: View {
    let onStart: () -> Void
    @State private var hello = UUID()

    var body: some View {
        GeometryReader { proxy in
            ScrollView {
                VStack(spacing: 0) {
                    Spacer(minLength: 24)
                    ZStack {
                        Circle().fill(Palette.accentSoft)
                        Circle().fill(Palette.accentSoft).padding(30)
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
                    Spacer(minLength: 32)
                    Button("Get Started", action: onStart)
                        .buttonStyle(ProminentButtonStyle())
                        .padding(.horizontal, 24)
                        .padding(.bottom, 24)
                }
                .frame(maxWidth: .infinity, minHeight: proxy.size.height)
            }
        }
        .background(Color(.systemBackground))
    }
}
