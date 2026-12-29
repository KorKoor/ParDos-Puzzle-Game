import SwiftUI
import Shared

// Modos sueltos (igual que en Android): acertijos del día, contrarreloj, un movimiento, relax, tableros con forma y editor.
// La lógica vive en `ArcadeSession` (módulo compartido), que responde en JSON.

struct HubTile: Decodable, Identifiable {
    let id: Int
    let value: Int
    let kind: String
    let row: Int
    let col: Int
    let merged: Bool
    let born: Bool
}

struct HubBoard: Decodable {
    let size: Int
    let walls: [Int]
    let portals: [Int]
    let tiles: [HubTile]
    let status: String
    let score: Int
    let moves: Int
    let bonusMs: Int
    let star: Int
    let target: Int
}

private struct HubShape: Decodable, Identifiable {
    let key: String
    let title: String
    let board: HubBoard
    var id: String { key }
}

private struct HubDaily: Decodable {
    var day: Int
    var marks: String
    var streak: Int
    var lastDone: Int
    let coins: Int
}

func decodeHub<T: Decodable>(_ type: T.Type, _ json: String) -> T? {
    guard let data = json.data(using: .utf8) else { return nil }
    return try? JSONDecoder().decode(type, from: data)
}

/// Texto traducido con huecos (%d, %@).
func locf(_ key: String, _ args: CVarArg...) -> String {
    return String(format: loc(key), arguments: args)
}

let deep = Color(hex: 0x14283F)
let deepSoft = Color(hex: 0x22466A)
let gilt = Color(hex: 0xF2C85B)

/// Día local (días desde 1970): los acertijos cambian a medianoche, como en Android.
private var todayNumber: Int {
    let now = Date()
    return Int((now.timeIntervalSince1970 + Double(TimeZone.current.secondsFromGMT(for: now))) / 86_400)
}

private enum HubPage: Equatable {
    case hub, daily, time, puzzle, relax, shapes, editor
    case shape(Int, String)
    case custom
    case expedition, garden
}

// MARK: - Tarjeta de Inicio

struct ModesCard: View {
    @EnvironmentObject var model: AppModel

    var body: some View {
        Button(action: { model.sheet = .modes }) {
            HStack(spacing: 14) {
                ArtView(id: "cozy.dice").frame(width: 58, height: 58)
                VStack(alignment: .leading, spacing: 3) {
                    Text(loc("MODOS"))
                        .font(.system(size: 11, weight: .heavy)).kerning(2.5).foregroundColor(gilt)
                    Text(loc("Expedición, jardín y más"))
                        .font(.system(size: 18, weight: .black, design: .rounded)).foregroundColor(.white)
                    Text(loc("Acertijos del día, contrarreloj, relax, formas y tus niveles"))
                        .font(.system(size: 11, weight: .semibold)).foregroundColor(.white.opacity(0.6))
                        .multilineTextAlignment(.leading)
                }
                Spacer(minLength: 0)
                Image(systemName: "chevron.right").font(.system(size: 14, weight: .black)).foregroundColor(.white.opacity(0.6))
            }
            .padding(16)
            .background(
                RoundedRectangle(cornerRadius: 24, style: .continuous)
                    .fill(LinearGradient(colors: [deep, deepSoft], startPoint: .topLeading, endPoint: .bottomTrailing))
            )
            .overlay(RoundedRectangle(cornerRadius: 24, style: .continuous).stroke(gilt.opacity(0.5), lineWidth: 1.2))
        }
        .buttonStyle(PlainButtonStyle())
    }
}

// MARK: - Hoja principal

struct ModesSheet: View {
    @EnvironmentObject var model: AppModel
    @State private var page: HubPage = .hub
    @State private var session = ArcadeSession()

    var body: some View {
        ZStack {
            LinearGradient(colors: [deep, deepSoft], startPoint: .top, endPoint: .bottom).ignoresSafeArea()
            content
        }
        // Deslizar hacia abajo es una jugada, no debe cerrar la pantalla
        .interactiveDismissDisabled(true)
    }

    @ViewBuilder
    private var content: some View {
        switch page {
        case .hub: HubList(open: { page = $0 }, close: { model.sheet = nil })
        case .daily: DailyGameView(session: session, back: { page = .hub })
        case .time: EndlessGameView(session: session, mode: .time, back: { page = .hub })
        case .relax: EndlessGameView(session: session, mode: .relax, back: { page = .hub })
        case .puzzle: PuzzleGameView(session: session, back: { page = .hub })
        case .shapes: ShapeListView(session: session, open: { page = .shape($0, $1) }, back: { page = .hub })
        case .shape(let index, let title):
            EndlessGameView(session: session, mode: .shape(index, title), back: { page = .shapes })
        case .editor: EditorView(session: session, play: { page = .custom }, back: { page = .hub })
        case .custom: EndlessGameView(session: session, mode: .custom, back: { page = .editor })
        case .expedition: ExpeditionView(back: { page = .hub })
        case .garden: GardenView(back: { page = .hub })
        }
    }
}

struct HubHeader: View {
    let title: String
    let subtitle: String
    let back: () -> Void

    var body: some View {
        HStack(spacing: 12) {
            Button(action: back) {
                Image(systemName: "chevron.left")
                    .font(.system(size: 17, weight: .black)).foregroundColor(.white)
                    .frame(width: 40, height: 40)
                    .background(Circle().fill(Color.white.opacity(0.14)))
            }
            VStack(alignment: .leading, spacing: 2) {
                Text(title).font(.system(size: 22, weight: .black, design: .rounded)).foregroundColor(.white)
                Text(subtitle).font(.system(size: 12, weight: .semibold)).foregroundColor(gilt)
            }
            Spacer(minLength: 0)
        }
    }
}

struct HubButton: View {
    let title: String
    var enabled: Bool = true
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Text(title)
                .font(.system(size: 14, weight: .black, design: .rounded))
                .foregroundColor(deep)
                .frame(maxWidth: .infinity)
                .padding(.vertical, 13)
                .background(
                    RoundedRectangle(cornerRadius: 18, style: .continuous)
                        .fill(LinearGradient(colors: [Color(hex: 0xFFE7A0), Color(hex: 0xD9A531)], startPoint: .top, endPoint: .bottom))
                )
        }
        .buttonStyle(PlainButtonStyle())
        .disabled(!enabled)
        .opacity(enabled ? 1 : 0.4)
    }
}

private struct HubList: View {
    let open: (HubPage) -> Void
    let close: () -> Void

    var body: some View {
        let store = UserDefaults.standard
        let streak = store.integer(forKey: "arcade.daily.streak")
        let done = store.integer(forKey: "arcade.daily.day") == todayNumber && (store.string(forKey: "arcade.daily.marks") ?? "").count >= 3
        let level = max(1, store.integer(forKey: "arcade.puzzle"))
        let record = store.integer(forKey: "arcade.time")
        return ScrollView(showsIndicators: false) {
            VStack(spacing: 10) {
                HubHeader(title: loc("Modos"), subtitle: loc("Partidas cortas, sin tocar tu mapa"), back: close)
                option("cozy.crown", "Expedición", loc("Fichas especiales, guardianes y una mejora tras cada tablero"), .expedition)
                option("cozy.heart", "Tu jardín", loc("Los guardianes que venciste viven aquí"), .garden)
                option("cozy.flame", "Acertijos del día",
                       done ? locf("Hechos por hoy · racha %d", streak) : locf("Tres para todos, un intento cada uno · racha %d", streak), .daily)
                option("cozy.timer", "Contrarreloj", locf("60 segundos. Las fusiones grandes dan tiempo. Récord: %d", record), .time)
                option("cozy.bolt", "Un movimiento", locf("Acertijo %d: un solo deslizamiento", level), .puzzle)
                option("cozy.heart", "Relax", loc("Sin reloj y sin perder. Solo juntar."), .relax)
                option("cozy.gift", "Tableros con forma", loc("Corazón, cruz, anillo, rombo, dos islas y portales"), .shapes)
                option("cozy.sparkles", "Editor de niveles", loc("Dibuja un tablero y compártelo con un código"), .editor)
            }
            .padding(16)
        }
    }

    private func option(_ art: String, _ title: String, _ detail: String, _ page: HubPage) -> some View {
        Button(action: {
            Haptics.select()
            open(page)
        }) {
            HStack(spacing: 14) {
                ArtView(id: art).frame(width: 46, height: 46)
                VStack(alignment: .leading, spacing: 2) {
                    Text(loc(title)).font(.system(size: 16, weight: .black, design: .rounded)).foregroundColor(.white)
                    Text(detail).font(.system(size: 12, weight: .semibold)).foregroundColor(.white.opacity(0.7))
                        .multilineTextAlignment(.leading)
                }
                Spacer(minLength: 0)
            }
            .padding(14)
            .background(RoundedRectangle(cornerRadius: 20, style: .continuous).fill(Color.white.opacity(0.10)))
            .overlay(RoundedRectangle(cornerRadius: 20, style: .continuous).stroke(Color.white.opacity(0.18), lineWidth: 1))
        }
        .buttonStyle(PlainButtonStyle())
    }
}

// MARK: - Tablero

/// Tablero con huecos, portales, casilla meta y fichas especiales.
struct HubBoardView: View {
    let board: HubBoard
    let side: CGFloat
    var fog: Bool = false
    var onCell: ((Int) -> Void)? = nil
    var onSwipe: ((Int) -> Void)? = nil

    private var gap: CGFloat { side < 150 ? 2 : (board.size >= 6 ? 5 : 8) }
    private var cell: CGFloat { (side - gap * CGFloat(board.size + 1)) / CGFloat(board.size) }

    private func center(_ row: Int, _ col: Int) -> CGPoint {
        return CGPoint(x: gap + CGFloat(col) * (cell + gap) + cell / 2, y: gap + CGFloat(row) * (cell + gap) + cell / 2)
    }

    private func center(_ index: Int) -> CGPoint { center(index / board.size, index % board.size) }

    var body: some View {
        ZStack {
            RoundedRectangle(cornerRadius: side * 0.06, style: .continuous).fill(Color.white.opacity(0.08))
            ForEach(0..<(board.size * board.size), id: \.self) { index in
                if !board.walls.contains(index) {
                    RoundedRectangle(cornerRadius: cell * 0.2, style: .continuous)
                        .fill(Color.white.opacity(0.10))
                        .frame(width: cell, height: cell)
                        .contentShape(Rectangle())
                        .position(center(index))
                        .onTapGesture { onCell?(index) }
                } else if onCell != nil {
                    // En el editor el hueco se sigue pudiendo tocar para quitarlo
                    Color.white.opacity(0.001)
                        .frame(width: cell, height: cell)
                        .position(center(index))
                        .onTapGesture { onCell?(index) }
                }
            }
            ForEach(Array(board.portals.enumerated()), id: \.offset) { item in
                let color = item.offset == 0 ? Color(hex: 0x6FD3FF) : Color(hex: 0xFF8AD8)
                ZStack {
                    Circle().fill(color.opacity(0.28))
                    Circle().stroke(color, lineWidth: max(2, cell * 0.07)).padding(cell * 0.16)
                    Circle().fill(color).frame(width: cell * 0.18, height: cell * 0.18)
                }
                .frame(width: cell, height: cell)
                .position(center(item.element))
                .allowsHitTesting(false)
            }
            ForEach(board.tiles) { tile in
                HubTileView(tile: tile, size: cell, fog: fog)
                    .position(center(tile.row, tile.col))
                    .allowsHitTesting(false)
            }
            // La meta va por encima de las fichas: casi siempre empieza ocupada
            if board.star >= 0 {
                let taken = board.tiles.contains { $0.row * board.size + $0.col == board.star }
                ZStack(alignment: taken ? .topTrailing : .center) {
                    RoundedRectangle(cornerRadius: cell * 0.22, style: .continuous).stroke(gilt, lineWidth: 4)
                    ArtView(id: "cozy.star").frame(width: cell * (taken ? 0.38 : 0.55), height: cell * (taken ? 0.38 : 0.55))
                }
                .frame(width: cell, height: cell)
                .position(center(board.star))
                .allowsHitTesting(false)
            }
        }
        .frame(width: side, height: side)
        .contentShape(Rectangle())
        .highPriorityGesture(
            DragGesture(minimumDistance: 18).onEnded { value in
                let t = value.translation
                if abs(t.width) > abs(t.height) {
                    onSwipe?(t.width > 0 ? 3 : 2)
                } else {
                    onSwipe?(t.height > 0 ? 1 : 0)
                }
            },
            including: onSwipe == nil ? .subviews : .all
        )
        .animation(.easeOut(duration: 0.12), value: board.moves)
    }
}

private struct HubTileView: View {
    let tile: HubTile
    let size: CGFloat
    var fog: Bool = false

    private var fill: Color {
        switch tile.kind {
        case "bomb": return Color(hex: 0x3A3F52)
        case "rock": return Color(hex: 0x6B7287)
        case "magnet": return Color(hex: 0xE0475B)
        case "wild": return Color(hex: 0x8E6BD6)
        case "ice": return Color(hex: 0xA9DCEF)
        default: return tileColor(tile.value)
        }
    }

    private var showsNumber: Bool { !["bomb", "rock", "magnet", "wild"].contains(tile.kind) }

    var body: some View {
        ZStack {
            RoundedRectangle(cornerRadius: size * 0.2, style: .continuous).fill(fill)
            RoundedRectangle(cornerRadius: size * 0.2, style: .continuous).stroke(Color.white.opacity(0.35), lineWidth: 1)
            if showsNumber {
                Text(fog ? "?" : "\(tile.value)")
                    .font(.system(size: size * (tile.value >= 1000 ? 0.28 : 0.40), weight: .black, design: .rounded))
                    .foregroundColor(tile.kind == "ice" ? deep : tileTextColor(tile.value))
                    .opacity(tile.kind == "ghost" ? 0.55 : 1)
            }
            mark
        }
        .frame(width: size, height: size)
        .scaleEffect(tile.merged ? 1.04 : 1)
    }

    @ViewBuilder
    private var mark: some View {
        switch tile.kind {
        case "wild": ArtView(id: "cozy.sparkles").padding(size * 0.14)
        case "magnet": ArtView(id: "mega.magnet").padding(size * 0.12)
        case "chain": ArtView(id: "mega.chain").padding(size * 0.04).opacity(0.9)
        case "bomb":
            Image(systemName: "burst.fill").font(.system(size: size * 0.42)).foregroundColor(gilt)
        case "rock":
            Image(systemName: "hexagon.fill").font(.system(size: size * 0.5)).foregroundColor(Color(hex: 0x4A5063))
        case "ice":
            Image(systemName: "snowflake").font(.system(size: size * 0.24, weight: .black)).foregroundColor(.white)
                .offset(x: size * 0.30, y: -size * 0.30)
        case "ghost":
            RoundedRectangle(cornerRadius: size * 0.2, style: .continuous)
                .stroke(Color.white, style: StrokeStyle(lineWidth: 2, dash: [5, 4]))
        default: EmptyView()
        }
    }
}

/// Cabecera arriba, tablero al centro (lo más grande que quepa) y pie abajo.
private struct HubGameLayout<Footer: View>: View {
    let title: String
    let subtitle: String
    let board: HubBoard
    let back: () -> Void
    let swipe: (Int) -> Void
    @ViewBuilder let footer: () -> Footer

    var body: some View {
        VStack(spacing: 12) {
            HubHeader(title: title, subtitle: subtitle, back: back)
            GeometryReader { geo in
                HubBoardView(board: board, side: min(geo.size.width, geo.size.height, 560), onSwipe: swipe)
                    .frame(width: geo.size.width, height: geo.size.height)
            }
            footer()
        }
        .padding(16)
    }
}

struct HubResult<Buttons: View>: View {
    let title: String
    let lines: [String]
    @ViewBuilder let buttons: () -> Buttons

    var body: some View {
        ZStack {
            Color.black.opacity(0.72).ignoresSafeArea()
            VStack(spacing: 10) {
                Text(title).font(.system(size: 22, weight: .black, design: .rounded)).foregroundColor(.white).multilineTextAlignment(.center)
                ForEach(lines, id: \.self) { line in
                    Text(line).font(.system(size: 14, weight: .bold)).foregroundColor(gilt).multilineTextAlignment(.center)
                }
                buttons()
            }
            .padding(20)
            .frame(maxWidth: 380)
            .background(RoundedRectangle(cornerRadius: 28, style: .continuous).fill(deepSoft))
            .overlay(RoundedRectangle(cornerRadius: 28, style: .continuous).stroke(gilt.opacity(0.6), lineWidth: 1.5))
            .padding(20)
        }
    }
}

extension AppModel {
    func payArcade(_ coins: Int) {
        guard coins > 0 else { return }
        _ = act { meta in
            meta.grantCoins(n: Int32(coins))
            return ""
        }
        refreshState()
    }

    /// Sonido de una jugada: según haya habido fusiones o solo movimiento.
    func arcadeSound(_ board: HubBoard) {
        if board.tiles.contains(where: { $0.merged }) {
            sounds.play(.merge_2)
            Haptics.select()
        } else {
            sounds.play(.tap_soft)
        }
    }
}

// MARK: - Contrarreloj, relax, formas y niveles propios

private enum EndlessMode: Equatable {
    case time, relax, custom
    case shape(Int, String)
}

private struct EndlessGameView: View {
    @EnvironmentObject var model: AppModel
    let session: ArcadeSession
    let mode: EndlessMode
    let back: () -> Void

    @State private var board: HubBoard?
    @State private var left = 60_000
    @State private var over = false
    @State private var paid = 0
    @State private var record = 0
    private let clock = Timer.publish(every: 0.1, on: .main, in: .common).autoconnect()

    private var recordKey: String? {
        switch mode {
        case .time: return "arcade.time"
        case .shape(let index, _): return "arcade.shape.\(index)"
        default: return nil
        }
    }

    private var title: String {
        switch mode {
        case .time: return loc("Contrarreloj")
        case .relax: return loc("Relax")
        case .custom: return loc("Tu nivel")
        case .shape(_, let name): return loc(name)
        }
    }

    private func subtitle(_ b: HubBoard) -> String {
        switch mode {
        case .time: return locf("%d s · puntos %d", (left + 999) / 1000, b.score)
        case .relax: return locf("Puntos %d · sin prisa", b.score)
        default:
            return b.target > 0 ? locf("Forma la ficha %d · %d jugadas", b.target, b.moves) : locf("La ficha más alta · %d jugadas", b.moves)
        }
    }

    private var hint: String {
        switch mode {
        case .time: return locf("Récord: %d · formar 32 o más da segundos", record)
        case .relax: return loc("Si el tablero se llena, se despeja solo")
        default:
            return (board?.portals.isEmpty ?? true) ? loc("Los huecos cortan el camino de las fichas") : loc("La ficha que termina en un portal sale por el otro")
        }
    }

    var body: some View {
        ZStack {
            if let b = board {
                HubGameLayout(title: title, subtitle: subtitle(b), board: b, back: back, swipe: swipe) {
                    Text(hint).font(.system(size: 12, weight: .semibold)).foregroundColor(.white.opacity(0.6)).multilineTextAlignment(.center)
                    HubButton(title: loc("Empezar de nuevo"), action: restart)
                }
                if over {
                    HubResult(
                        title: loc(b.status == "won" ? "¡Conseguido!" : (mode == .time && left <= 0 ? "¡Se acabó el tiempo!" : "Sin movimientos")),
                        lines: [recordKey == nil ? locf("Puntos: %d", b.score) : locf("Puntos: %d · récord %d", b.score, record)]
                            + (paid > 0 ? [locf("+%d monedas", paid)] : [])
                    ) {
                        HubButton(title: loc("Otra vez"), action: restart)
                        HubButton(title: loc("Volver"), action: back)
                    }
                }
            }
        }
        .onAppear(perform: restart)
        .onReceive(clock) { _ in
            guard mode == .time, !over, board != nil else { return }
            left = max(0, left - 100)
            if left == 0 { finish() }
        }
    }

    private func restart() {
        let seed = Int32.random(in: 1...1_000_000)
        let json: String
        switch mode {
        case .time: json = session.startTime(seed: seed)
        case .relax: json = session.startRelax(seed: seed)
        case .custom: json = session.startDraft(seed: seed)
        case .shape(let index, _): json = session.startShape(index: Int32(index), seed: seed)
        }
        left = 60_000
        over = false
        paid = 0
        record = recordKey.map { UserDefaults.standard.integer(forKey: $0) } ?? 0
        board = decodeHub(HubBoard.self, json)
    }

    private func swipe(_ dir: Int) {
        guard !over, let old = board, let next = decodeHub(HubBoard.self, session.move(dir: Int32(dir))), next.moves != old.moves else { return }
        model.arcadeSound(next)
        left += next.bonusMs
        board = next
        if next.status != "playing" { finish() }
    }

    private func finish() {
        guard !over, let b = board else { return }
        over = true
        if let key = recordKey, b.score > record {
            record = b.score
            UserDefaults.standard.set(b.score, forKey: key)
        }
        if case .shape(let index, _) = mode, b.status == "won" {
            UserDefaults.standard.set(true, forKey: "arcade.won.\(index)")
        }
        paid = Int(session.reward())
        model.payArcade(paid)
    }
}

private struct ShapeListView: View {
    let session: ArcadeSession
    let open: (Int, String) -> Void
    let back: () -> Void

    var body: some View {
        let shapes = decodeHub([HubShape].self, session.shapes()) ?? []
        let store = UserDefaults.standard
        return ScrollView(showsIndicators: false) {
            VStack(spacing: 12) {
                HubHeader(title: loc("Tableros con forma"), subtitle: loc("Forma la ficha meta"), back: back)
                LazyVGrid(columns: [GridItem(.flexible(), spacing: 10), GridItem(.flexible(), spacing: 10)], spacing: 10) {
                    ForEach(Array(shapes.enumerated()), id: \.offset) { item in
                        Button(action: { open(item.offset, item.element.title) }) {
                            VStack(spacing: 6) {
                                HubBoardView(board: item.element.board, side: 110).allowsHitTesting(false)
                                Text(loc(item.element.title)).font(.system(size: 15, weight: .black, design: .rounded)).foregroundColor(.white)
                                Text(store.bool(forKey: "arcade.won.\(item.offset)")
                                     ? locf("Superado · récord %d", store.integer(forKey: "arcade.shape.\(item.offset)"))
                                     : locf("Meta %d", item.element.board.target))
                                    .font(.system(size: 11, weight: .bold)).foregroundColor(gilt)
                            }
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 12)
                            .background(RoundedRectangle(cornerRadius: 20, style: .continuous).fill(Color.white.opacity(0.08)))
                        }
                        .buttonStyle(PlainButtonStyle())
                    }
                }
            }
            .padding(16)
        }
    }
}

// MARK: - Un solo movimiento

private struct PuzzleGameView: View {
    @EnvironmentObject var model: AppModel
    let session: ArcadeSession
    let back: () -> Void

    @State private var board: HubBoard?
    @State private var level = 1

    var body: some View {
        ZStack {
            if let b = board {
                HubGameLayout(title: locf("Acertijo %d", level), subtitle: locf("Forma un %d en la estrella", b.target),
                              board: b, back: back, swipe: swipe) {
                    if b.status == "won" {
                        Text(loc("¡Exacto!")).font(.system(size: 18, weight: .black)).foregroundColor(gilt)
                        HubButton(title: loc("Siguiente acertijo")) { load(level + 1) }
                    } else if b.status == "lost" {
                        Text(loc("Ahí no era. Mira otra vez.")).font(.system(size: 14, weight: .semibold)).foregroundColor(.white)
                        HubButton(title: loc("Reintentar")) { load(level) }
                    } else {
                        Text(loc("Tienes un solo movimiento. Solo una dirección lo consigue."))
                            .font(.system(size: 12, weight: .semibold)).foregroundColor(.white.opacity(0.6)).multilineTextAlignment(.center)
                    }
                }
            }
        }
        .onAppear { load(max(1, UserDefaults.standard.integer(forKey: "arcade.puzzle"))) }
    }

    private func load(_ number: Int) {
        level = number
        board = decodeHub(HubBoard.self, session.startPuzzle(level: Int32(number)))
    }

    private func swipe(_ dir: Int) {
        guard let old = board, old.status == "playing",
              let next = decodeHub(HubBoard.self, session.move(dir: Int32(dir))), next.moves != old.moves else { return }
        model.arcadeSound(next)
        board = next
        // El premio solo la primera vez que se resuelve cada acertijo
        if next.status == "won" && level >= max(1, UserDefaults.standard.integer(forKey: "arcade.puzzle")) {
            UserDefaults.standard.set(level + 1, forKey: "arcade.puzzle")
            model.payArcade(15)
        }
    }
}

// MARK: - Acertijos del día

private struct DailyGameView: View {
    @EnvironmentObject var model: AppModel
    let session: ArcadeSession
    let back: () -> Void

    @State private var board: HubBoard?
    @State private var progress: HubDaily?
    @State private var index = 0
    @State private var earned = 0
    @State private var shared: ShareItem?

    var body: some View {
        ZStack {
            if let b = board, let p = progress {
                let done = p.marks.count >= 3
                HubGameLayout(title: loc("Acertijos del día"), subtitle: locf("Forma un %d en la estrella", b.target),
                              board: b, back: back, swipe: swipe) {
                    HStack(spacing: 8) {
                        ForEach(0..<3, id: \.self) { i in
                            Circle().fill(dotColor(p.marks, i)).frame(width: 14, height: 14)
                        }
                    }
                    if b.status != "playing" && !done {
                        Text(loc(b.status == "won" ? "¡Exacto!" : "Ahí no era.")).font(.system(size: 16, weight: .black)).foregroundColor(gilt)
                        HubButton(title: loc("Siguiente acertijo")) { load(index + 1) }
                    } else {
                        Text(loc("Un solo intento. Piensa antes de deslizar."))
                            .font(.system(size: 12, weight: .semibold)).foregroundColor(.white.opacity(0.6))
                    }
                }
                if done {
                    HubResult(
                        title: locf("%d de 3 acertados", p.marks.filter { $0 == "1" }.count),
                        lines: [locf("Racha: %d", p.streak)] + (earned > 0 ? [locf("+%d monedas", earned)] : []) + [loc("Mañana hay tres nuevos.")]
                    ) {
                        HubButton(title: loc("Compartir")) { share(p) }
                        HubButton(title: loc("Volver"), action: back)
                    }
                }
            }
        }
        .onAppear(perform: start)
        .sheet(item: $shared) { item in ShareSheet(text: item.text) }
    }

    private func dotColor(_ marks: String, _ i: Int) -> Color {
        let list = Array(marks)
        guard i < list.count else { return Color.white.opacity(0.2) }
        return list[i] == "1" ? Color(hex: 0x6FD39A) : Color(hex: 0xE06A6A)
    }

    private func start() {
        let store = UserDefaults.standard
        let json = session.daily(day: Int32(todayNumber), savedDay: Int32(store.integer(forKey: "arcade.daily.day")),
                                 marks: store.string(forKey: "arcade.daily.marks") ?? "",
                                 streak: Int32(store.integer(forKey: "arcade.daily.streak")),
                                 lastDone: Int32(store.integer(forKey: "arcade.daily.last")))
        progress = decodeHub(HubDaily.self, json)
        load(min(progress?.marks.count ?? 0, 2))
    }

    private func load(_ number: Int) {
        index = number
        board = decodeHub(HubBoard.self, session.startDaily(day: Int32(todayNumber), index: Int32(number)))
    }

    private func swipe(_ dir: Int) {
        guard let old = board, let p = progress, old.status == "playing", p.marks.count < 3,
              let next = decodeHub(HubBoard.self, session.move(dir: Int32(dir))), next.moves != old.moves else { return }
        model.arcadeSound(next)
        board = next
        let json = session.dailyRecord(day: Int32(p.day), savedDay: Int32(p.day), marks: p.marks, streak: Int32(p.streak),
                                       lastDone: Int32(p.lastDone), solved: next.status == "won")
        guard let updated = decodeHub(HubDaily.self, json) else { return }
        // Se guarda en el momento: salir no regala otro intento
        let store = UserDefaults.standard
        store.set(updated.day, forKey: "arcade.daily.day")
        store.set(updated.marks, forKey: "arcade.daily.marks")
        store.set(updated.streak, forKey: "arcade.daily.streak")
        store.set(updated.lastDone, forKey: "arcade.daily.last")
        earned += updated.coins
        model.payArcade(updated.coins)
        progress = updated
    }

    private func share(_ p: HubDaily) {
        let squares = p.marks.map { $0 == "1" ? "🟩" : "⬜" }.joined()
        shared = ShareItem(text: "ParDos · \(loc("Acertijos del día"))\n\(squares)\n\(locf("Racha: %d", p.streak))")
    }
}

// MARK: - Editor

private struct EditorView: View {
    @EnvironmentObject var model: AppModel
    let session: ArcadeSession
    let play: () -> Void
    let back: () -> Void

    @State private var board: HubBoard?
    @State private var tool = "number"
    @State private var value = 2
    @State private var code = ""
    @State private var message = ""
    @State private var shared: ShareItem?

    private let tools = [("number", "Número"), ("wall", "Hueco"), ("erase", "Borrar"), ("portal", "Portal"), ("wild", "Comodín"),
                         ("bomb", "Bomba"), ("magnet", "Imán"), ("ghost", "Fantasma"), ("ice", "Hielo"), ("chain", "Cadena"), ("rock", "Roca")]
    private let values = [2, 4, 8, 16, 32, 64, 128, 256]
    private let goals = [0, 32, 64, 128, 256, 512, 1024]

    var body: some View {
        ScrollView(showsIndicators: false) {
            VStack(spacing: 12) {
                HubHeader(title: loc("Editor de niveles"), subtitle: loc("Toca una casilla para pintar"), back: back)
                if let b = board {
                    HubBoardView(board: b, side: min(UIScreen.main.bounds.width - 40, 420), onCell: { cell in
                        model.sounds.play(.tap_soft)
                        board = decodeHub(HubBoard.self, session.paint(cell: Int32(cell), tool: tool, value: Int32(value)))
                    })
                    choices("Pintar", tools.map { loc($0.1) }, selected: tools.firstIndex { $0.0 == tool }) { tool = tools[$0].0 }
                    choices("Número", values.map { "\($0)" }, selected: values.firstIndex(of: value)) { value = values[$0] }
                    choices("Meta", goals.map { $0 == 0 ? loc("Libre") : "\($0)" }, selected: goals.firstIndex(of: b.target)) {
                        board = decodeHub(HubBoard.self, session.setGoal(goal: Int32(goals[$0])))
                    }
                    choices("Tamaño", [3, 4, 5, 6].map { "\($0)x\($0)" }, selected: [3, 4, 5, 6].firstIndex(of: b.size)) {
                        board = decodeHub(HubBoard.self, session.setSize(size: Int32($0 + 3)))
                    }
                }
                HubButton(title: loc("Jugar este nivel"), enabled: session.playable(), action: play)
                HubButton(title: loc("Compartir código"), enabled: session.playable()) {
                    shared = ShareItem(text: loc("Juega mi nivel de ParDos: copia este código y pégalo en Modos › Editor") + "\n" + session.code())
                }
                Text(loc("¿Te mandaron un nivel? Pega aquí el código"))
                    .font(.system(size: 13, weight: .bold)).foregroundColor(.white)
                TextField("PN1-...", text: $code)
                    .autocapitalization(.none)
                    .disableAutocorrection(true)
                    .foregroundColor(.white)
                    .padding(14)
                    .background(RoundedRectangle(cornerRadius: 14, style: .continuous).fill(Color.white.opacity(0.12)))
                if !message.isEmpty {
                    Text(message).font(.system(size: 12, weight: .bold)).foregroundColor(gilt)
                }
                HubButton(title: loc("Cargar y jugar"), enabled: !code.isEmpty) {
                    if session.load(text: code) {
                        code = ""
                        play()
                    } else {
                        message = loc("Ese código no está completo o tiene un error.")
                    }
                }
            }
            .padding(16)
        }
        .onAppear { board = decodeHub(HubBoard.self, session.editor()) }
        .sheet(item: $shared) { item in ShareSheet(text: item.text) }
    }

    private func choices(_ title: String, _ options: [String], selected: Int?, pick: @escaping (Int) -> Void) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(loc(title)).font(.system(size: 11, weight: .black)).kerning(2).foregroundColor(gilt)
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 6) {
                    ForEach(Array(options.enumerated()), id: \.offset) { item in
                        Button(action: { pick(item.offset) }) {
                            Text(item.element)
                                .font(.system(size: 13, weight: .black, design: .rounded))
                                .foregroundColor(item.offset == selected ? deep : .white)
                                .padding(.horizontal, 14).padding(.vertical, 10)
                                .background(RoundedRectangle(cornerRadius: 12, style: .continuous)
                                    .fill(item.offset == selected ? gilt : Color.white.opacity(0.12)))
                        }
                        .buttonStyle(PlainButtonStyle())
                    }
                }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}
