import SwiftUI
import WidgetKit
import ZujajDraw

/// Not part of the app: shows the lock-screen widgets on a plain page, because a simulator without a screen paints them grey on its lock screen.
@main
struct Lab: App { var body: some Scene { WindowGroup { Page() } } }
struct Page: View {
    @State private var all: [LockShot] = []
    var body: some View {
        VStack(alignment: .leading, spacing: 7) {
            ForEach(Array(all.enumerated()), id: \.offset) { k, e in
                HStack(spacing: 10) {
                    LockView(kind: Int32(k), e: e, drawnAs: .accessoryRectangular).frame(width: 162, height: 72).background(.black.opacity(0.18))
                    LockView(kind: Int32(k), e: e, drawnAs: .accessoryCircular).frame(width: 72, height: 72).background(.black.opacity(0.18))
                    LockView(kind: Int32(k), e: e, drawnAs: .accessoryInline).font(.system(size: 13)).lineLimit(2).frame(width: 110)
                }
            }
        }
        .foregroundStyle(.white).environment(\.colorScheme, .dark)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(LinearGradient(colors: [.indigo, .black], startPoint: .top, endPoint: .bottom).ignoresSafeArea())
        .task { var l: [LockShot] = []; for k in Int32(0)...8 { l.append(LockShot(date: .now, i: await info(k, k == 5 ? -1 : 0, .now))) }; all = l }
    }
}
