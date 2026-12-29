import SwiftUI
import Shared

// Año Nuevo: "Las 12 campanadas" (del 29 de diciembre al 10 de enero), igual que en Android.

private struct NewYearData: Decodable {
    struct Bell: Decodable {
        let number: Int
        let title: String
        let value: Int
        let target: Int
        let coins: Int
        let gems: Int
        let chests: Int
        let done: Bool
        let claimed: Bool
    }
    let active: Bool
    let year: Int?
    let giftClaimed: Bool?
    let giftCoins: Int?
    let giftGems: Int?
    let bells: [Bell]?
}

private let night = Color(hex: 0x10142E)
private let nightSoft = Color(hex: 0x2A2160)
private let champagne = Color(hex: 0xF4D58A)

private extension AppModel {
    func loadNewYear() -> NewYearData? {
        guard let data = decodeHub(NewYearData.self, meta.partyState()), data.active else { return nil }
        return data
    }
}

/// Confeti que titila detrás de la fiesta. Queda quieto si el teléfono pide reducir el movimiento.
private struct NewYearSparkles: View {
    var count: Int = 18
    @Environment(\.accessibilityReduceMotion) private var still
    @State private var lit = false

    var body: some View {
        GeometryReader { geo in
            ForEach(0..<count, id: \.self) { i in
                dot(i, width: geo.size.width, height: geo.size.height)
            }
        }
        .allowsHitTesting(false)
        .onAppear { lit = !still }
    }

    private func dot(_ i: Int, width: CGFloat, height: CGFloat) -> some View {
        let colors: [Color] = [champagne, Color(hex: 0xFF8AD8), Color(hex: 0x6FD3FF)]
        let x = CGFloat((i * 73 + 29) % 100) / 100
        let y = CGFloat((i * 41 + 11) % 100) / 100
        let size = CGFloat(3 + i % 4)
        let speed = Animation.easeInOut(duration: 1.1 + Double(i % 5) * 0.3).repeatForever(autoreverses: true)
        return Circle()
            .fill(colors[i % colors.count])
            .frame(width: size, height: size)
            .opacity(lit == (i % 2 == 0) ? 0.85 : 0.2)
            .position(x: x * width, y: y * height)
            .animation(still ? nil : speed, value: lit)
    }
}

/// Tarjeta de Inicio; fuera de la temporada no se ve.
struct NewYearCard: View {
    @EnvironmentObject var model: AppModel
    @State private var open = false

    var body: some View {
        if let data = model.loadNewYear() {
            let bells = data.bells ?? []
            let claimed = bells.filter { $0.claimed }.count
            let waiting = bells.filter { $0.done && !$0.claimed }.count + (data.giftClaimed == true ? 0 : 1)
            Button(action: { open = true }) {
                HStack(spacing: 14) {
                    ArtView(id: "cozy.party").frame(width: 58, height: 58)
                    VStack(alignment: .leading, spacing: 3) {
                        Text(locf("AÑO NUEVO %d", data.year ?? 2027))
                            .font(.system(size: 11, weight: .heavy)).kerning(2.5).foregroundColor(champagne)
                        Text(loc("Las 12 campanadas"))
                            .font(.system(size: 18, weight: .black, design: .rounded)).foregroundColor(.white)
                        Text(waiting > 0 ? locf("Tienes %d premios esperando", waiting) : locf("%d de 12 campanadas", claimed))
                            .font(.system(size: 11, weight: .semibold)).foregroundColor(.white.opacity(0.7))
                    }
                    Spacer(minLength: 0)
                    Image(systemName: "chevron.right").font(.system(size: 14, weight: .black)).foregroundColor(.white.opacity(0.6))
                }
                .padding(16)
                .background(RoundedRectangle(cornerRadius: 24, style: .continuous)
                    .fill(LinearGradient(colors: [night, nightSoft], startPoint: .topLeading, endPoint: .bottomTrailing)))
                .overlay(NewYearSparkles(count: 14))
                .overlay(RoundedRectangle(cornerRadius: 24, style: .continuous).stroke(champagne.opacity(0.7), lineWidth: 1.5))
            }
            .buttonStyle(PlainButtonStyle())
            .sheet(isPresented: $open) { NewYearSheet(close: { open = false }) }
        }
    }
}

private struct NewYearSheet: View {
    @EnvironmentObject var model: AppModel
    let close: () -> Void

    var body: some View {
        let data = model.loadNewYear()
        return ZStack {
            LinearGradient(colors: [night, nightSoft], startPoint: .top, endPoint: .bottom).ignoresSafeArea()
            NewYearSparkles(count: 40).ignoresSafeArea()
            ScrollView(showsIndicators: false) {
                VStack(spacing: 12) {
                    HubHeader(title: locf("Feliz %d", data?.year ?? 2027), subtitle: loc("Doce retos, como las doce uvas"), back: close)
                    if let d = data {
                        if d.giftClaimed != true {
                            VStack(spacing: 8) {
                                ArtView(id: "cozy.gift").frame(width: 64, height: 64)
                                Text(locf("Tu regalo: %d monedas, %d gemas y un cofre épico", d.giftCoins ?? 0, d.giftGems ?? 0))
                                    .font(.system(size: 13, weight: .bold)).foregroundColor(.white).multilineTextAlignment(.center)
                                HubButton(title: loc("Abrir regalo")) { claim { $0.partyGift() } }
                            }
                            .padding(16)
                            .background(RoundedRectangle(cornerRadius: 22, style: .continuous).fill(Color.white.opacity(0.10)))
                        }
                        ForEach(d.bells ?? [], id: \.number) { bell($0) }
                        Text(loc("La campanada 12 regala la skin Nochevieja"))
                            .font(.system(size: 12, weight: .semibold)).foregroundColor(champagne)
                    }
                }
                .padding(16)
            }
        }
    }

    private func bell(_ b: NewYearData.Bell) -> some View {
        HStack(spacing: 12) {
            Text("\(b.number)")
                .font(.system(size: 15, weight: .black, design: .rounded))
                .foregroundColor(b.done ? night : .white)
                .frame(width: 34, height: 34)
                .background(Circle().fill(b.done ? champagne : Color.white.opacity(0.14)))
            VStack(alignment: .leading, spacing: 4) {
                Text(loc(b.title)).font(.system(size: 14, weight: .black, design: .rounded)).foregroundColor(.white)
                ProgressView(value: Double(b.value), total: Double(max(1, b.target))).tint(champagne)
                Text(detail(b))
                    .font(.system(size: 11, weight: .semibold)).foregroundColor(.white.opacity(0.65))
            }
            if b.claimed {
                Image(systemName: "checkmark.circle.fill").foregroundColor(champagne)
            } else if b.done {
                Button(action: { claim { $0.partyClaim(number: Int32(b.number)) } }) {
                    Text(loc("Cobrar"))
                        .font(.system(size: 12, weight: .black)).foregroundColor(night)
                        .padding(.horizontal, 12).padding(.vertical, 8)
                        .background(Capsule().fill(champagne))
                }
                .buttonStyle(PlainButtonStyle())
            }
        }
        .padding(12)
        .background(RoundedRectangle(cornerRadius: 18, style: .continuous).fill(Color.white.opacity(0.08)))
    }

    private func detail(_ b: NewYearData.Bell) -> String {
        var text: String = "\(b.value)/\(b.target) · "
        text += locf("%d monedas · %d gemas", b.coins, b.gems)
        if b.chests > 0 {
            text += " · "
            text += locf("%d cofres épicos", b.chests)
        }
        return text
    }

    private func claim(_ block: (MetaSession) -> String) {
        _ = model.act(block)
        model.sounds.play(.merge_max)
        Haptics.select()
        model.refreshState()
    }
}
