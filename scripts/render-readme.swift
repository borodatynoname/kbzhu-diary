import AppKit
import CoreGraphics
import ImageIO
import UniformTypeIdentifiers

// Run from the repository root: swift scripts/render-readme.swift
// Screens stay unmodified; only schematic device frames and the surrounding layout are drawn.
let root = URL(fileURLWithPath: FileManager.default.currentDirectoryPath)
func color(_ hex: UInt32) -> CGColor {
    CGColor(red: CGFloat((hex >> 16) & 255) / 255,
            green: CGFloat((hex >> 8) & 255) / 255,
            blue: CGFloat(hex & 255) / 255, alpha: 1)
}
struct Canvas {
    let width: CGFloat
    let height: CGFloat
    let context: CGContext
    init(_ width: Int, _ height: Int) {
        self.width = CGFloat(width)
        self.height = CGFloat(height)
        context = CGContext(data: nil, width: width, height: height, bitsPerComponent: 8,
                            bytesPerRow: width * 4, space: CGColorSpace(name: CGColorSpace.sRGB)!,
                            bitmapInfo: CGImageAlphaInfo.noneSkipLast.rawValue)!
        context.setAllowsAntialiasing(true)
        let gradient = CGGradient(colorsSpace: CGColorSpace(name: CGColorSpace.sRGB),
                                  colors: [color(0xF5FAF7), color(0xEDF2F7)] as CFArray,
                                  locations: [0, 1])!
        context.drawLinearGradient(gradient, start: CGPoint(x: 0, y: self.height),
                                   end: CGPoint(x: self.width, y: 0), options: [])
    }
    func rect(_ x: CGFloat, _ y: CGFloat, _ w: CGFloat, _ h: CGFloat) -> CGRect {
        CGRect(x: x, y: height - y - h, width: w, height: h)
    }
    func rounded(_ x: CGFloat, _ y: CGFloat, _ w: CGFloat, _ h: CGFloat,
                 radius: CGFloat, fill: CGColor) {
        context.setFillColor(fill)
        context.addPath(CGPath(roundedRect: rect(x, y, w, h), cornerWidth: radius,
                               cornerHeight: radius, transform: nil))
        context.fillPath()
    }
    func text(_ value: String, x: CGFloat, y: CGFloat, w: CGFloat, h: CGFloat,
              size: CGFloat, weight: NSFont.Weight = .regular, hex: UInt32 = 0x17252B) {
        let paragraph = NSMutableParagraphStyle()
        paragraph.alignment = .center
        paragraph.lineBreakMode = .byWordWrapping
        let attributes: [NSAttributedString.Key: Any] = [
            .font: NSFont.systemFont(ofSize: size, weight: weight),
            .foregroundColor: NSColor(cgColor: color(hex))!, .paragraphStyle: paragraph,
        ]
        NSGraphicsContext.saveGraphicsState()
        NSGraphicsContext.current = NSGraphicsContext(cgContext: context, flipped: false)
        NSAttributedString(string: value, attributes: attributes).draw(in: rect(x, y, w, h))
        NSGraphicsContext.restoreGraphicsState()
    }
    @discardableResult
    func phone(_ file: String, x: CGFloat, y: CGFloat, w: CGFloat, iphone: Bool = false) -> CGFloat {
        let url = root.appendingPathComponent("docs/screenshots/\(file)")
        let source = CGImageSourceCreateWithURL(url as CFURL, nil)!
        let image = CGImageSourceCreateImageAtIndex(source, 0, nil)!
        let inset = w * 0.024
        let screenWidth = w - inset * 2
        let screenHeight = screenWidth * CGFloat(image.height) / CGFloat(image.width)
        let h = screenHeight + inset * 2
        let radius = w * (iphone ? 0.13 : 0.105)
        context.saveGState()
        context.setShadow(offset: CGSize(width: 0, height: -15), blur: 35,
                          color: CGColor(gray: 0.12, alpha: 0.22))
        rounded(x, y, w, h, radius: radius, fill: color(0x42504D))
        context.restoreGState()
        rounded(x + 2, y + 2, w - 4, h - 4, radius: radius - 2, fill: color(0x111819))
        context.saveGState()
        let screen = rect(x + inset, y + inset, screenWidth, screenHeight)
        context.addPath(CGPath(roundedRect: screen, cornerWidth: radius - inset,
                               cornerHeight: radius - inset, transform: nil))
        context.clip()
        context.draw(image, in: screen)
        context.restoreGState()
        // Schematic hardware: the simulator screenshots themselves omit the camera cutouts.
        if iphone {
            rounded(x + w * 0.345, y + inset + w * 0.025, w * 0.31, w * 0.085,
                    radius: w * 0.043, fill: color(0x050707))
        } else {
            rounded(x + w * 0.484, y + inset + w * 0.041, w * 0.032, w * 0.032,
                    radius: w * 0.016, fill: color(0x050707))
        }
        rounded(x + w - 1, y + h * 0.23, 4, h * 0.09, radius: 2, fill: color(0x35423F))
        rounded(x - 3, y + h * 0.18, 4, h * 0.055, radius: 2, fill: color(0x35423F))
        return h
    }
    func save(_ name: String) {
        let url = root.appendingPathComponent("docs/images/\(name)")
        let destination = CGImageDestinationCreateWithURL(url as CFURL, UTType.png.identifier as CFString, 1, nil)!
        CGImageDestinationAddImage(destination, context.makeImage()!, nil)
        precondition(CGImageDestinationFinalize(destination))
        print(url.path)
    }
}

let hero = Canvas(1600, 1480)
hero.text("КБЖУ ДНЕВНИК", x: 100, y: 34, w: 1400, h: 40, size: 23, weight: .semibold, hex: 0x008566)
hero.text("Один дневник. Две платформы.", x: 90, y: 91, w: 1420, h: 90, size: 67, weight: .bold)
hero.text("Калории, БЖУ и история питания — всегда под рукой.", x: 100, y: 193, w: 1400, h: 52, size: 30, hex: 0x62716F)
let androidHeight = hero.phone("android-home.png", x: 245, y: 292, w: 480)
let iphoneHeight = hero.phone("iphone-home.png", x: 875, y: 292, w: 480, iphone: true)
hero.text("Android", x: 245, y: 332 + androidHeight, w: 480, h: 55, size: 33, weight: .semibold)
hero.text("iPhone", x: 875, y: 332 + iphoneHeight, w: 480, h: 55, size: 33, weight: .semibold)
hero.save("overview.png")

let gallery = Canvas(1800, 1440)
gallery.text("От продукта до дневной цели", x: 100, y: 60, w: 1600, h: 85, size: 58, weight: .bold)
let cards: [(String, String, String, CGFloat)] = [
    ("android-diary.png", "Дневник", "Записи и история по дням", 80),
    ("android-add.png", "Порция", "Масса и мгновенный расчёт КБЖУ", 670),
    ("android-profile.png", "Цели", "Расчёт нормы или свои значения", 1260),
]
for (file, title, caption, x) in cards {
    gallery.text(title, x: x - 20, y: 190, w: 500, h: 55, size: 35, weight: .semibold, hex: 0x008566)
    gallery.text(caption, x: x - 30, y: 252, w: 520, h: 40, size: 23, hex: 0x62716F)
    gallery.phone(file, x: x, y: 320, w: 460)
}
gallery.save("screens.png")
