import SwiftUI
import Shared

// La Expedición y el Jardín, iguales que en Android. La lógica vive en `ExpeditionSession` (módulo compartido).

private struct ExChoice: Decodable, Identifiable {
    let key: String
    let title: String
    let detail: String
    let level: Int
    var id: String { key }
}

private struct ExRun: Decodable {
    let board: HubBoard
    let stage: Int
    let lives: Int
    let undos: Int
    let brooms: Int
    let canUndo: Bool
    let coins: Int
    let gems: Int
    let boss: Bool
    let bossHp: Int
    let bossMax: Int
    let guardian: String
    let taunt: String
    let motif: String
    let art: String
    let thanks: String
    let attack: String
    let attackIn: Int
    let fog: Bool
    let choices: [ExChoice]
}

private struct GardenData: Decodable {
    struct Item: Decodable { let art: String; let name: String; let stars: Int; let open: Bool }
    struct Buddy: Decodable { let key: String; let art: String; let title: String; let ability: String; let line: String; let needs: Int; let open: Bool; let bond: Int }
    struct Friend: Decodable { let name: String; let art: String; let thanks: String }
    struct Page: Decodable { let seeds: Int; let title: String; let text: String; let open: Bool }
    let items: [Item]
    let companions: [Buddy]
    let guardians: [Friend]
    let story: [Page]
}

/// Lo que se guarda en el teléfono. El prefijo "meta_" hace que "borrar progreso" también lo limpie.
private enum ExSave {
    static let run = "meta_ex_run"
    static let best = "meta_ex_best"
    static let companion = "meta_ex_companion"
    static let recovered = "meta_ex_recovered"
    static func bond(_ companion: String) -> String { "meta_ex_bond_\(companion)" }

    static var buddy: String { UserDefaults.standard.string(forKey: companion) ?? "BUNNY" }
    static var friends: [String] { UserDefaults.standard.stringArray(forKey: recovered) ?? [] }
}

struct ExpeditionView: View {
    @EnvironmentObject var model: AppModel
    let back: () -> Void

    @State private var session = ExpeditionSession()
    @State private var run: ExRun?
    @State private var rescued: ExRun?

    var body: some View {
        ZStack {
            if let r = run {
                VStack(spacing: 10) {
                    HubHeader(title: locf("Expedición · tablero %d", r.stage),
                              subtitle: locf("%d monedas · vidas %d", r.coins, r.lives), back: back)
                    goal(r)
                    GeometryReader { geo in
                        HubBoardView(board: r.board, side: min(geo.size.width, geo.size.height, 520), fog: r.fog, onSwipe: swipe)
                            .frame(width: geo.size.width, height: geo.size.height)
                    }
                    Text(loc("Comodín: duplica · Bomba: limpia · Imán: atrae a su pareja · Fantasma: atraviesa · Hielo, cadena y roca: fusiona al lado"))
                        .font(.system(size: 11, weight: .semibold)).foregroundColor(.white.opacity(0.55)).multilineTextAlignment(.center)
                    HStack(spacing: 10) {
                        HubButton(title: locf("Deshacer (%d)", r.undos), enabled: r.canUndo) {
                            model.sounds.play(.tap)
                            apply(session.undo())
                        }
                        HubButton(title: locf("Escoba (%d)", r.brooms), enabled: r.brooms > 0 && r.board.status == "playing") {
                            model.sounds.play(.tap)
                            apply(session.broom())
                        }
                    }
                }
                .padding(16)
                if r.board.status == "choosing" { choosing(r) }
                if r.board.status == "lost" {
                    HubResult(title: loc("Fin de la expedición"),
                              lines: [locf("Tableros superados: %d", r.stage - 1), locf("+%d monedas · +%d gemas", r.coins, r.gems)]) {
                        HubButton(title: loc("Otra expedición"), action: start)
                        HubButton(title: loc("Volver"), action: back)
                    }
                }
            }
        }
        .onAppear(perform: start)
    }

    @ViewBuilder
    private func goal(_ r: ExRun) -> some View {
        if r.boss {
            HStack(spacing: 10) {
                BossEmblemView(motif: r.motif, size: 46, locked: false)
                VStack(alignment: .leading, spacing: 4) {
                    Text(r.guardian).font(.system(size: 14, weight: .black, design: .rounded)).foregroundColor(.white)
                    ProgressView(value: Double(r.bossHp), total: Double(max(1, r.bossMax))).tint(Color(hex: 0xFF7A9C))
                    Text(locf("Vida %d/%d · %@ en %d jugadas", r.bossHp, r.bossMax, loc(r.attack), r.attackIn))
                        .font(.system(size: 11, weight: .semibold)).foregroundColor(.white.opacity(0.7))
                }
            }
            if !r.taunt.isEmpty {
                Text("«\(loc(r.taunt))»").font(.system(size: 12, weight: .semibold)).foregroundColor(gilt).multilineTextAlignment(.center)
            }
        } else {
            Text(locf("Forma la ficha %d", r.board.target))
                .font(.system(size: 14, weight: .black, design: .rounded)).foregroundColor(.white)
        }
    }

    private func choosing(_ r: ExRun) -> some View {
        HubResult(title: locf("¡Tablero %d superado!", r.stage), lines: []) {
            if let friend = rescued {
                ArtView(id: friend.art).frame(width: 72, height: 72)
                Text(locf("%@ vuelve a tu jardín", friend.guardian)).font(.system(size: 14, weight: .black)).foregroundColor(gilt)
                Text("«\(loc(friend.thanks))»").font(.system(size: 12, weight: .semibold)).foregroundColor(.white.opacity(0.8))
                    .multilineTextAlignment(.center)
            }
            Text(loc("Elige una mejora")).font(.system(size: 13, weight: .bold)).foregroundColor(gilt)
            ForEach(r.choices) { perk in
                Button(action: {
                    model.sounds.play(.tap)
                    Haptics.select()
                    rescued = nil
                    apply(session.choose(perk: perk.key))
                }) {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(loc(perk.title) + (perk.level > 0 ? "  " + locf("nv %d", perk.level + 1) : ""))
                            .font(.system(size: 16, weight: .black, design: .rounded)).foregroundColor(.white)
                        Text(loc(perk.detail)).font(.system(size: 12, weight: .semibold)).foregroundColor(.white.opacity(0.7))
                            .multilineTextAlignment(.leading)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(14)
                    .background(RoundedRectangle(cornerRadius: 18, style: .continuous).fill(Color.white.opacity(0.1)))
                    .overlay(RoundedRectangle(cornerRadius: 18, style: .continuous).stroke(gilt.opacity(0.5), lineWidth: 1))
                }
                .buttonStyle(PlainButtonStyle())
            }
        }
    }

    private func start() {
        let store = UserDefaults.standard
        let buddy = ExSave.buddy
        let json = session.open(saved: store.string(forKey: ExSave.run) ?? "", companion: buddy,
                                together: Int32(store.integer(forKey: ExSave.bond(buddy))), seed: Int32.random(in: 1...1_000_000))
        rescued = nil
        apply(json)
    }

    /// Muestra la partida y la guarda en cada cambio.
    private func apply(_ json: String) {
        guard let next = decodeHub(ExRun.self, json) else { return }
        run = next
        if next.board.status != "lost" {
            UserDefaults.standard.set(session.saved(), forKey: ExSave.run)
        }
    }

    private func swipe(_ dir: Int) {
        guard let old = run, old.board.status == "playing",
              let next = decodeHub(ExRun.self, session.move(dir: Int32(dir))), next.board.moves != old.board.moves || next.stage != old.stage
        else { return }
        model.arcadeSound(next.board)
        run = next
        let store = UserDefaults.standard
        if next.board.status == "lost" {
            model.sounds.play(.tap_soft)
            // Primero se borra la partida: así se paga una sola vez
            store.removeObject(forKey: ExSave.run)
            if next.stage - 1 > store.integer(forKey: ExSave.best) { store.set(next.stage - 1, forKey: ExSave.best) }
            model.payExpedition(coins: next.coins, gems: next.gems)
            return
        }
        store.set(session.saved(), forKey: ExSave.run)
        if next.board.status == "choosing" {
            Haptics.select()
            let key = ExSave.bond(ExSave.buddy)
            store.set(store.integer(forKey: key) + 1, forKey: key)
            var friends = ExSave.friends
            if old.boss && !friends.contains(old.guardian) {
                friends.append(old.guardian)
                store.set(friends, forKey: ExSave.recovered)
                rescued = old
            }
        }
    }
}

private extension AppModel {
    func payExpedition(coins: Int, gems: Int) {
        _ = act { meta in
            meta.grantCoins(n: Int32(coins))
            meta.grantGems(n: Int32(gems))
            return ""
        }
        refreshState()
    }
}

struct GardenView: View {
    @EnvironmentObject var model: AppModel
    let back: () -> Void

    @State private var data: GardenData?
    @State private var buddy = ExSave.buddy

    private let columns = [GridItem(.adaptive(minimum: 92), spacing: 10)]

    var body: some View {
        ScrollView(showsIndicators: false) {
            VStack(alignment: .leading, spacing: 14) {
                HubHeader(title: loc("Tu jardín"), subtitle: loc("Las estrellas de tu mapa lo hacen crecer"), back: back)
                if let d = data {
                    section(loc("ADORNOS"))
                    LazyVGrid(columns: columns, spacing: 10) {
                        ForEach(d.items, id: \.art) { item in
                            tile(art: item.art, name: loc(item.name), note: item.open ? "" : locf("%d estrellas", item.stars), open: item.open)
                        }
                    }
                    section(loc("COMPAÑERO"))
                    ForEach(d.companions, id: \.key) { companion($0) }
                    section(loc("GUARDIANES QUE VOLVIERON"))
                    if d.guardians.isEmpty {
                        Text(loc("Vence guardianes en la Expedición para traerlos.")).font(.system(size: 12, weight: .semibold)).foregroundColor(.white.opacity(0.65))
                    }
                    LazyVGrid(columns: columns, spacing: 10) {
                        ForEach(d.guardians, id: \.name) { friend in tile(art: friend.art, name: friend.name, note: "", open: true) }
                    }
                    section(loc("LA HISTORIA"))
                    ForEach(d.story, id: \.seeds) { page in
                        VStack(alignment: .leading, spacing: 4) {
                            Text(page.open ? loc(page.title) : locf("Recupera %d guardianes", page.seeds))
                                .font(.system(size: 14, weight: .black, design: .serif)).foregroundColor(page.open ? gilt : .white.opacity(0.5))
                            if page.open {
                                Text(loc(page.text)).font(.system(size: 12, weight: .medium)).foregroundColor(.white.opacity(0.85))
                            }
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding(14)
                        .background(RoundedRectangle(cornerRadius: 18, style: .continuous).fill(Color.white.opacity(0.08)))
                    }
                }
            }
            .padding(16)
        }
        .onAppear(perform: load)
    }

    private func section(_ title: String) -> some View {
        Text(title).font(.system(size: 11, weight: .black)).kerning(2).foregroundColor(gilt)
    }

    private func tile(art: String, name: String, note: String, open: Bool) -> some View {
        VStack(spacing: 4) {
            ArtView(id: art).frame(width: 58, height: 58).opacity(open ? 1 : 0.25).saturation(open ? 1 : 0)
            Text(name).font(.system(size: 11, weight: .heavy)).foregroundColor(.white).lineLimit(1).minimumScaleFactor(0.7)
            if !note.isEmpty {
                Text(note).font(.system(size: 10, weight: .semibold)).foregroundColor(.white.opacity(0.55))
            }
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 10)
        .background(RoundedRectangle(cornerRadius: 18, style: .continuous).fill(Color.white.opacity(0.08)))
    }

    private func companion(_ c: GardenData.Buddy) -> some View {
        let chosen = c.key == buddy
        return Button(action: {
            guard c.open else { return }
            Haptics.select()
            buddy = c.key
            UserDefaults.standard.set(c.key, forKey: ExSave.companion)
        }) {
            HStack(spacing: 12) {
                ArtView(id: c.art).frame(width: 52, height: 52).opacity(c.open ? 1 : 0.25).saturation(c.open ? 1 : 0)
                VStack(alignment: .leading, spacing: 2) {
                    Text("\(loc(c.title))  \(String(repeating: "♥", count: c.open ? c.bond : 0))")
                        .font(.system(size: 14, weight: .black, design: .rounded)).foregroundColor(.white)
                    Text(c.open ? loc(c.ability) : locf("Recupera %d guardianes", c.needs))
                        .font(.system(size: 12, weight: .semibold)).foregroundColor(.white.opacity(0.7))
                    if chosen {
                        Text("«\(loc(c.line))»").font(.system(size: 11, weight: .semibold)).foregroundColor(gilt)
                    }
                }
                .multilineTextAlignment(.leading)
                Spacer(minLength: 0)
                if chosen { Image(systemName: "checkmark.circle.fill").foregroundColor(gilt) }
            }
            .padding(12)
            .background(RoundedRectangle(cornerRadius: 18, style: .continuous).fill(Color.white.opacity(chosen ? 0.16 : 0.08)))
        }
        .buttonStyle(PlainButtonStyle())
    }

    private func load() {
        let store = UserDefaults.standard
        let bonds = ["BUNNY", "CAT", "BEAR", "PANDA", "TURTLE", "OWL", "DRAGON", "RACCOON"]
            .map { "\($0):\(store.integer(forKey: ExSave.bond($0)))" }.joined(separator: ",")
        let json = ExpeditionSession().garden(stars: Int32(model.state?.totalStars ?? 0),
                                              recovered: ExSave.friends.joined(separator: "|"), bonds: bonds)
        data = decodeHub(GardenData.self, json)
    }
}
