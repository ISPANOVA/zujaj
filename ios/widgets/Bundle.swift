import WidgetKit
import SwiftUI

@main
struct ZujajBundle: WidgetBundle {
    var body: some Widget { HomeBundle().body; LockBundle().body }
}
