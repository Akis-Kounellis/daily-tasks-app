import SwiftUI

enum TallyMood {
    case welcome, idle, empty, done, loading, error
}

/// Tally, the notecard mascot, drawn from the same 120 × 120 artwork and colour roles as the design prototypes.
/// Light uses the approved "role" palette, dark the approved "final" palette.
struct TallyView: View {
    let mood: TallyMood
    var size: CGFloat = 120
    /// A new value plays the celebration (done) or hello (welcome) motion once. Nil = still.
    var celebrate: UUID? = nil

    @Environment(\.colorScheme) private var colorScheme
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var lift: CGFloat = 0
    @State private var wave: Double = 0

    var body: some View {
        Canvas { context, canvasSize in
            let scale = canvasSize.width / 120
            context.scaleBy(x: scale, y: scale)
            TallyArt.draw(in: &context, mood: mood, palette: colorScheme == .dark ? .dark : .light, wave: wave)
        }
        .frame(width: size, height: size)
        .offset(y: lift * size / 120)
        .accessibilityHidden(true)
        .task(id: celebrate) { await play() }
    }

    @MainActor
    private func play() async {
        guard celebrate != nil, !reduceMotion else { return }
        switch mood {
        case .done:
            withAnimation(.easeOut(duration: 0.3)) { lift = -8 }
            try? await Task.sleep(for: .milliseconds(300))
            withAnimation(.spring(response: 0.45, dampingFraction: 0.45)) { lift = 0 }
        case .welcome:
            for angle in [-16.0, 10, -8, 0] {
                withAnimation(.easeInOut(duration: 0.2)) { wave = angle }
                try? await Task.sleep(for: .milliseconds(200))
            }
        default:
            break
        }
    }
}

struct TallyPalette {
    let card, line: Color
    let fold: Color?
    let face, limb, clip, box, boxOn: Color
    let boxOff: Color?
    let check, rule: Color
    let ruleOpacity, lineWidth, limbWidth: CGFloat
    let shadow, tertiary, secondary: Color

    static let light = TallyPalette(
        card: Color(hex: 0xFFDBCE), line: Color(hex: 0x994A2F), fold: nil,
        face: Color(hex: 0x7A3319), limb: Color(hex: 0x994A2F), clip: Color(hex: 0x3D5B6B),
        box: Color(hex: 0x994A2F), boxOn: Color(hex: 0x994A2F), boxOff: Color(hex: 0xFFFFFF),
        check: Color(hex: 0xFFFFFF), rule: Color(hex: 0x7A3319),
        ruleOpacity: 0.55, lineWidth: 4, limbWidth: 5,
        shadow: Color(hex: 0x211A17), tertiary: Color(hex: 0x3D5B6B), secondary: Color(hex: 0x76574B))

    static let dark = TallyPalette(
        card: Color(hex: 0xFFDBCE), line: Color(hex: 0xFFB59B), fold: Color(hex: 0xFFB59B),
        face: Color(hex: 0x5C1A05), limb: Color(hex: 0xFFB59B), clip: Color(hex: 0xA6CBDE),
        box: Color(hex: 0x7A3319), boxOn: Color(hex: 0x7A3319), boxOff: nil,
        check: Color(hex: 0xFFDBCE), rule: Color(hex: 0x5C1A05),
        ruleOpacity: 0.45, lineWidth: 3, limbWidth: 5.5,
        shadow: Color(hex: 0xEEE0DA), tertiary: Color(hex: 0xA6CBDE), secondary: Color(hex: 0xE6BEAF))
}

extension Color {
    init(hex: UInt32) {
        self.init(.sRGB,
                  red: Double((hex >> 16) & 0xFF) / 255,
                  green: Double((hex >> 8) & 0xFF) / 255,
                  blue: Double(hex & 0xFF) / 255,
                  opacity: 1)
    }
}

enum TallyArt {
    static func draw(in c: inout GraphicsContext, mood: TallyMood, palette p: TallyPalette, wave: Double) {
        let W = mood == .welcome, I = mood == .idle, E = mood == .empty, D = mood == .done
        let Lo = mood == .loading, Er = mood == .error

        // Face geometry for the notecard character.
        let lx: CGFloat = 50, rx: CGFloat = 70, ey: CGFloat = 54, erx: CGFloat = 4, ery: CGFloat = 5, my: CGFloat = 67
        let look: CGFloat = E ? 2 : Lo ? -1.5 : 0
        let lookY: CGFloat = E ? -2 : 0

        let limb = StrokeStyle(lineWidth: p.limbWidth, lineCap: .round)
        let line = StrokeStyle(lineWidth: p.lineWidth, lineCap: .round, lineJoin: .round)

        // Shadow
        c.fill(Path(ellipseIn: CGRect(x: 30, y: 108, width: 60, height: 8)), with: .color(p.shadow.opacity(0.1)))

        // Arms
        let leftArm: String = D ? "M28 64 L14 44" : "M28 70 L16 84"
        let rightArm: String = W ? "M92 66 L106 46" : E ? "M92 72 L110 66" : D ? "M92 64 L106 44" : Er ? "M92 70 L106 60" : "M92 70 L104 84"
        c.stroke(path(leftArm), with: .color(p.limb), style: limb)
        var right = path(rightArm)
        if W && wave != 0 {
            let t = CGAffineTransform(translationX: 92, y: 66).rotated(by: wave * .pi / 180).translatedBy(x: -92, y: -66)
            right = right.applying(t)
        }
        c.stroke(right, with: .color(p.limb), style: limb)
        // Legs
        c.stroke(path("M48 104 L46 114 M72 104 L74 114"), with: .color(p.limb), style: limb)

        // Card, folded corner, clip
        let card = path("M38 26 L78 26 L94 42 L94 96 Q94 106 84 106 L36 106 Q26 106 26 96 L26 38 Q26 26 38 26 Z")
        c.fill(card, with: .color(p.card))
        c.stroke(card, with: .color(p.line), style: line)
        let fold = path("M78 26 L78 36 Q78 42 84 42 L94 42")
        if let f = p.fold { c.fill(fold, with: .color(f)) }
        c.stroke(fold, with: .color(p.line), style: line)
        c.fill(Path(roundedRect: CGRect(x: 44, y: 19, width: 24, height: 12), cornerRadius: 4), with: .color(p.clip))

        // Checklist
        let box1On = W || I || D || Er
        let box2On = D
        for (y, on) in [(CGFloat(78), box1On), (CGFloat(92), box2On)] {
            let box = Path(roundedRect: CGRect(x: 36, y: y, width: 10, height: 10), cornerRadius: 3)
            if on { c.fill(box, with: .color(p.boxOn)) } else if let off = p.boxOff { c.fill(box, with: .color(off)) }
            c.stroke(box, with: .color(p.box), lineWidth: 2.5)
        }
        let ruleStyle = StrokeStyle(lineWidth: 3, lineCap: .round)
        c.stroke(path("M51 83 L82 83"), with: .color(p.rule.opacity(p.ruleOpacity)), style: ruleStyle)
        c.stroke(path("M51 97 L74 97"), with: .color(p.rule.opacity(p.ruleOpacity)), style: ruleStyle)
        let checkStyle = StrokeStyle(lineWidth: 2, lineCap: .round, lineJoin: .round)
        if box1On { c.stroke(path("M38.5 83 L40.5 85.5 L44 80.5"), with: .color(p.check), style: checkStyle) }
        if box2On { c.stroke(path("M38.5 97 L40.5 99.5 L44 94.5"), with: .color(p.check), style: checkStyle) }

        // Eyes
        let featureStroke = StrokeStyle(lineWidth: 3.5, lineCap: .round)
        if D {
            func happy(_ cx: CGFloat) -> String { "M\(cx - 6) \(ey + 2) Q\(cx) \(ey - 7) \(cx + 6) \(ey + 2)" }
            c.stroke(path(happy(lx) + " " + happy(rx)), with: .color(p.face), style: featureStroke)
        } else {
            let h = (I || Lo) ? ery * 0.92 : ery
            for x in [lx + look, rx + look] {
                c.fill(Path(ellipseIn: CGRect(x: x - erx, y: ey + lookY - h, width: erx * 2, height: h * 2)), with: .color(p.face))
            }
        }

        // Mouth
        if W || D {
            let w: CGFloat = W ? 9 : 11, d: CGFloat = W ? 14 : 18
            let mouth = path("M\(60 - w) \(my - 2) Q60 \(my + d) \(60 + w) \(my - 2) Z")
            c.fill(mouth, with: .color(p.face))
            c.stroke(mouth, with: .color(p.face), style: StrokeStyle(lineWidth: 2, lineJoin: .round))
        } else {
            let (w, d): (CGFloat, CGFloat) = Lo ? (5, 3) : Er ? (6, 5) : I ? (7, 6) : (8, 8)
            c.stroke(path("M\(60 - w) \(my) Q60 \(my + d) \(60 + w) \(my)"), with: .color(p.face), style: featureStroke)
        }

        // Extras
        if E {
            c.stroke(path("M114 46 L114 58 M108 52 L120 52"), with: .color(p.tertiary), style: StrokeStyle(lineWidth: 4, lineCap: .round))
        }
        if D {
            let r1 = Path(roundedRect: CGRect(x: 16, y: 20, width: 8, height: 4), cornerRadius: 2)
                .applying(rotation(-30, about: CGPoint(x: 20, y: 22)))
            let r2 = Path(roundedRect: CGRect(x: 96, y: 30, width: 8, height: 4), cornerRadius: 2)
                .applying(rotation(35, about: CGPoint(x: 100, y: 32)))
            c.fill(r1, with: .color(p.tertiary))
            c.fill(r2, with: .color(p.tertiary))
            c.fill(Path(ellipseIn: CGRect(x: 96.5, y: 12.5, width: 7, height: 7)), with: .color(p.secondary))
            c.fill(Path(ellipseIn: CGRect(x: 27, y: 5, width: 6, height: 6)), with: .color(p.secondary))
        }
    }

    private static func rotation(_ degrees: CGFloat, about point: CGPoint) -> CGAffineTransform {
        CGAffineTransform(translationX: point.x, y: point.y)
            .rotated(by: degrees * .pi / 180)
            .translatedBy(x: -point.x, y: -point.y)
    }

    /// Minimal SVG path parser for the absolute M, L, Q, C and Z commands used by the artwork.
    static func path(_ d: String) -> Path {
        var tokens: [String] = []
        var current = ""
        for ch in d {
            if ch.isLetter {
                if !current.isEmpty { tokens.append(current); current = "" }
                tokens.append(String(ch))
            } else if ch == " " || ch == "," {
                if !current.isEmpty { tokens.append(current); current = "" }
            } else if ch == "-" && !current.isEmpty {
                tokens.append(current); current = "-"
            } else {
                current.append(ch)
            }
        }
        if !current.isEmpty { tokens.append(current) }

        var p = Path()
        var command = "M"
        var n: [CGFloat] = []
        for token in tokens {
            if let value = Double(token) {
                n.append(CGFloat(value))
                switch command {
                case "M" where n.count == 2:
                    p.move(to: CGPoint(x: n[0], y: n[1])); n = []; command = "L"
                case "L" where n.count == 2:
                    p.addLine(to: CGPoint(x: n[0], y: n[1])); n = []
                case "Q" where n.count == 4:
                    p.addQuadCurve(to: CGPoint(x: n[2], y: n[3]), control: CGPoint(x: n[0], y: n[1])); n = []
                case "C" where n.count == 6:
                    p.addCurve(to: CGPoint(x: n[4], y: n[5]), control1: CGPoint(x: n[0], y: n[1]), control2: CGPoint(x: n[2], y: n[3])); n = []
                default:
                    break
                }
            } else {
                command = token.uppercased()
                n = []
                if command == "Z" { p.closeSubpath() }
            }
        }
        return p
    }
}
