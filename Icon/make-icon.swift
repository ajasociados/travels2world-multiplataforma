// Dibuja el icono de Travels2World (1024×1024): un globo terráqueo con un avión que le da la vuelta.
// Uso: swift Icon/make-icon.swift Icon/icon-1024.png
import AppKit
let s: CGFloat = 1024
let img = NSImage(size: NSSize(width: s, height: s))
img.lockFocus()

// Fondo: del azul profundo al celeste
NSGradient(colors: [NSColor(red: 0.07, green: 0.20, blue: 0.52, alpha: 1),
                    NSColor(red: 0.11, green: 0.47, blue: 0.86, alpha: 1),
                    NSColor(red: 0.33, green: 0.80, blue: 0.95, alpha: 1)])!
    .draw(in: NSRect(x: 0, y: 0, width: s, height: s), angle: -90)

// Globo
let c = NSPoint(x: 512, y: 470), r: CGFloat = 300
let globe = NSBezierPath(ovalIn: NSRect(x: c.x - r, y: c.y - r, width: 2 * r, height: 2 * r))
NSGradient(colors: [NSColor(red: 0.20, green: 0.62, blue: 0.95, alpha: 1), NSColor(red: 0.02, green: 0.30, blue: 0.62, alpha: 1)])!
    .draw(in: globe, relativeCenterPosition: NSPoint(x: -0.35, y: 0.4))

// Continentes (formas suaves), recortados al globo
NSGraphicsContext.saveGraphicsState()
globe.addClip()
NSColor(red: 0.30, green: 0.80, blue: 0.45, alpha: 1).setFill()
func blob(_ pts: [(CGFloat, CGFloat)]) {
    let q = pts.map { NSPoint(x: c.x + $0.0 * r, y: c.y + $0.1 * r) }
    let p = NSBezierPath()
    let start = NSPoint(x: (q[0].x + q[1].x) / 2, y: (q[0].y + q[1].y) / 2)
    p.move(to: start)
    for i in 1...q.count {
        let a = q[i % q.count], b = q[(i + 1) % q.count]
        p.curve(to: NSPoint(x: (a.x + b.x) / 2, y: (a.y + b.y) / 2), controlPoint1: a, controlPoint2: a)
    }
    p.close(); p.fill()
}
// América
blob([(-0.62, 0.62), (-0.25, 0.70), (-0.18, 0.40), (-0.38, 0.18), (-0.20, -0.05), (-0.12, -0.45), (-0.30, -0.80), (-0.45, -0.40), (-0.55, 0.05), (-0.75, 0.30)])
// Europa y África
blob([(0.18, 0.66), (0.48, 0.62), (0.52, 0.38), (0.38, 0.30), (0.55, 0.05), (0.50, -0.35), (0.32, -0.62), (0.20, -0.25), (0.10, 0.05), (0.24, 0.30)])
NSGraphicsContext.restoreGraphicsState()

// Meridianos y paralelos
NSColor(white: 1, alpha: 0.35).setStroke()
for f in [0.55, 1.1] as [CGFloat] {
    let w = r * f
    let m = NSBezierPath(ovalIn: NSRect(x: c.x - w / 2, y: c.y - r, width: w, height: 2 * r))
    m.lineWidth = 8; m.stroke()
}
let v = NSBezierPath(); v.move(to: NSPoint(x: c.x, y: c.y - r)); v.line(to: NSPoint(x: c.x, y: c.y + r)); v.lineWidth = 8; v.stroke()
for f in [-0.5, 0.0, 0.5] as [CGFloat] {
    let y = c.y + f * r, half = sqrt(r * r - (f * r) * (f * r))
    let l = NSBezierPath(); l.move(to: NSPoint(x: c.x - half, y: y)); l.line(to: NSPoint(x: c.x + half, y: y))
    l.lineWidth = 8; l.stroke()
}
NSColor(white: 1, alpha: 0.85).setStroke()
globe.lineWidth = 10; globe.stroke()

// Ruta punteada alrededor del globo
let rr = r + 95
let route = NSBezierPath()
route.appendArc(withCenter: c, radius: rr, startAngle: 200, endAngle: 48, clockwise: true)
route.lineWidth = 16; route.lineCapStyle = .round
route.setLineDash([2, 44], count: 2, phase: 0)
NSColor.white.setStroke(); route.stroke()

// Avión al final de la ruta, mirando en el sentido del recorrido (horario: tangente = ángulo − 90°)
let deg: CGFloat = 40
let ang = deg * .pi / 180
let pos = NSPoint(x: c.x + rr * cos(ang), y: c.y + rr * sin(ang))
var t = AffineTransform(translationByX: pos.x, byY: pos.y)
t.rotate(byRadians: ang - .pi / 2)
let plane = NSBezierPath()
plane.move(to: NSPoint(x: 110, y: 0))
plane.curve(to: NSPoint(x: 70, y: 16), controlPoint1: NSPoint(x: 108, y: 10), controlPoint2: NSPoint(x: 90, y: 16))
plane.line(to: NSPoint(x: 20, y: 16)); plane.line(to: NSPoint(x: -30, y: 95)); plane.line(to: NSPoint(x: -58, y: 95))
plane.line(to: NSPoint(x: -22, y: 16)); plane.line(to: NSPoint(x: -75, y: 16)); plane.line(to: NSPoint(x: -95, y: 50))
plane.line(to: NSPoint(x: -115, y: 50)); plane.line(to: NSPoint(x: -100, y: 0))
plane.line(to: NSPoint(x: -115, y: -50)); plane.line(to: NSPoint(x: -95, y: -50)); plane.line(to: NSPoint(x: -75, y: -16))
plane.line(to: NSPoint(x: -22, y: -16)); plane.line(to: NSPoint(x: -58, y: -95)); plane.line(to: NSPoint(x: -30, y: -95))
plane.line(to: NSPoint(x: 20, y: -16)); plane.line(to: NSPoint(x: 70, y: -16))
plane.curve(to: NSPoint(x: 110, y: 0), controlPoint1: NSPoint(x: 90, y: -16), controlPoint2: NSPoint(x: 108, y: -10))
plane.close()
plane.transform(using: t)
NSColor.white.setFill(); plane.fill()

img.unlockFocus()
let rep = NSBitmapImageRep(data: img.tiffRepresentation!)!
let out = NSBitmapImageRep(bitmapDataPlanes: nil, pixelsWide: 1024, pixelsHigh: 1024, bitsPerSample: 8, samplesPerPixel: 4, hasAlpha: true, isPlanar: false, colorSpaceName: .deviceRGB, bytesPerRow: 0, bitsPerPixel: 0)!
NSGraphicsContext.saveGraphicsState(); NSGraphicsContext.current = NSGraphicsContext(bitmapImageRep: out)
rep.draw(in: NSRect(x: 0, y: 0, width: 1024, height: 1024)); NSGraphicsContext.restoreGraphicsState()
try! out.representation(using: .png, properties: [:])!.write(to: URL(fileURLWithPath: CommandLine.arguments[1]))
