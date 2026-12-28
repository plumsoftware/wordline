import AppKit
import CoreText
import Accelerate
let base = "docs/spec/Game_UI_Redesign/"
let out = "docs/rustore/promo-v4/"
let root = "app/src/main/res/"
let fontURL = URL(fileURLWithPath:root+"font/nunito_black.ttf")
let face = CGFont(CGDataProvider(url:fontURL as CFURL)!)!
CTFontManagerRegisterGraphicsFont(face,nil)
func col(_ v:Int,_ a:CGFloat=1)->NSColor { NSColor(srgbRed:CGFloat(v>>16)/255,green:CGFloat(v>>8&255)/255,blue:CGFloat(v&255)/255,alpha:a) }
typealias F = CGFloat
func r(_ x:F,_ y:F,_ w:F,_ h:F)->CGRect { CGRect(x:x,y:1920-y-h,width:w,height:h) }
func box(_ rect:CGRect,_ radius:F,_ color:NSColor){
 color.setFill(); NSBezierPath(roundedRect:rect,xRadius:radius,yRadius:radius).fill()
}
func grad(_ rect:CGRect,_ colors:[Int],_ angle:F = -90) {
 NSGradient(colors:colors.map{col($0)})!.draw(in:rect,angle:angle)
}
func load(_ p:String)->CGImage { CGImageSourceCreateImageAtIndex(CGImageSourceCreateWithURL(URL(fileURLWithPath:p) as CFURL,nil)!,0,nil)! }
func txt(_ s:String,_ size:F,_ color:Int)->NSAttributedString {
 NSAttributedString(string:s,attributes:[.font:NSFont(name:face.postScriptName! as String,size:size)!, .foregroundColor:col(color)])
}
func centerText(_ s:String,_ x:F,_ y:F,_ size:F,_ c:Int) {
 let line = txt(s,size,c); line.draw(at:CGPoint(x:x-line.size().width/2,y:1920-y-line.size().height/2))
}
let game = "references/02_approved_gameplay_worlds.png"
let worlds = "mockups/04_worlds_shop_achievements.png"
let daily = "references/01_approved_home_daily.png"
let rows:[(String,String,String,String,Int,Int,String,Int,Int)] = [
("01-bay","Собирайте ","слова",game,0,510,"01_cozy_bay",0x0044ab,0x00c5e0),
("02-sakura","Играйте без ","спешки",game,516,505,"02_sakura_garden",0x86217e,0xff75a1),
("03-snow","Тренируйте ","память",game,1027,509,"03_snowy_valley",0x3130ae,0x57b8ff),
("04-worlds","Открывайте ","миры",worlds,0,505,"06_tropical_island",0x00515a,0x00be94),
("05-achievements","Следите за ","успехами",worlds,1032,504,"05_lavender_hill",0x66119a,0xd66efc),
("06-daily","Зарядка для ","ума",daily,634,620,"04_autumn_forest",0x9d2445,0xff8549)]
func canvas(_ w:Int,_ h:Int)->CGContext{
 let c=CGContext(data:nil,width:w,height:h,bitsPerComponent:8,bytesPerRow:0,space:CGColorSpace(name:CGColorSpace.sRGB)!,bitmapInfo:CGImageAlphaInfo.premultipliedLast.rawValue)!
 NSGraphicsContext.current=NSGraphicsContext(cgContext:c,flipped:false); c.interpolationQuality = .high;return c
}
func save(_ img:CGImage,_ name:String) throws {
 let b=NSBitmapImageRep(cgImage:img)
 var q=0.94
 while true {
 let data=b.representation(using:.jpeg,properties:[.compressionFactor:q])!
 if data.count<5000000 { try data.write(to:URL(fileURLWithPath:out+name+".jpg"));break }
 q -= 0.06
 }
}
var posters=[CGImage]()
for (i,row) in rows.enumerated(){
 let (name,first,last,file,x,w,bg,dark,light)=row
 let c=canvas(1080,1920)
 let full=r(0,0,1080,1920)
 grad(full,[dark,light,dark])
 c.saveGState();c.setAlpha(0.82)
 c.draw(load(base+"assets/backgrounds/"+bg+".png"),in:full)
 c.restoreGState()
 NSGradient(colors:[col(dark),col(dark,0.84),col(dark,0)])!.draw(in:r(0,0,1080,650),angle:-90)
 c.saveGState()
 c.translateBy(x:540,y:990)
 for _ in 0..<26 {
 c.rotate(by:2*F.pi/26)
 c.move(to:.zero);c.addLine(to:CGPoint(x:1130,y:-55));c.addLine(to:CGPoint(x:1130,y:55));c.closePath()
 c.setFillColor(col(0xffffff,0.095).cgColor);c.fillPath()
 }
 c.restoreGState()
 for (xx,yy,sz) in [(58,349,21),(1019,492,28),(42,1222,16),(1011,1636,19),(76,1690,30),(986,292,10),(1028,1140,11),(72,818,12)]{
 c.saveGState();c.translateBy(x:F(xx),y:1920-F(yy));c.scaleBy(x:F(sz),y:F(sz))
 c.move(to:CGPoint(x:0,y:1.35))
 for _ in 0..<4 { c.addQuadCurve(to:CGPoint(x:1,y:0),control:CGPoint(x:0.11,y:0.08));c.rotate(by: -F.pi/2) }
 c.setFillColor(col(0xfff9cd).cgColor);c.fillPath();c.restoreGState()
 }
 var sourcePixels = vImage_Buffer(data:c.data!,height:1920,width:1080,rowBytes:c.bytesPerRow)
 let buffer = UnsafeMutableRawPointer.allocate(byteCount:c.bytesPerRow*1920,alignment:64)
 var scratch = vImage_Buffer(data:buffer,height:1920,width:1080,rowBytes:c.bytesPerRow)
 for kernel: UInt32 in [19,21] {
     vImageBoxConvolve_ARGB8888(&sourcePixels,&scratch,nil,0,0,kernel,kernel,nil,vImage_Flags(kvImageEdgeExtend))
     vImageBoxConvolve_ARGB8888(&scratch,&sourcePixels,nil,0,0,kernel,kernel,nil,vImage_Flags(kvImageEdgeExtend))
 }
 buffer.deallocate()
 let headline=NSMutableAttributedString(attributedString:txt(first,105,0xffffff))
 headline.append(txt(last,105,0xffe142))
 let line=CTLineCreateWithAttributedString(headline)
 let bounds=CTLineGetBoundsWithOptions(line,.useGlyphPathBounds)
 c.saveGState();c.translateBy(x:540,y:1920-132)
 c.scaleBy(x:min(1,974/bounds.width),y:1)
 c.textMatrix = .identity
 c.setShadow(offset:CGSize(width:0,height:-7),blur:0,color:col(0x101139,0.63).cgColor)
 c.textPosition=CGPoint(x:-bounds.midX,y:0);CTLineDraw(line,c);c.restoreGState()
 let body=r(105,185,870,1702)
 c.saveGState();c.setShadow(offset:CGSize(width:0,height:-12),blur:42,color:col(0x00102b,0.85).cgColor)
 box(body,114,col(0x15151b));c.restoreGState()
 for (xx,yy,hh) in [(97,430,54),(97,561,112),(97,712,112),(972,638,181)] {
 let key=r(F(xx),F(yy),11,F(hh))
 c.saveGState(); NSBezierPath(roundedRect:key,xRadius:5,yRadius:5).addClip()
 grad(key,[0x151820,0xe6e4de,0x928e8b,0x454449,0xdedbd8,0x212329])
 c.restoreGState()
 }
 c.saveGState(); NSBezierPath(roundedRect:body,xRadius:114,yRadius:114).addClip()
 grad(body,[0x23252b,0xfffcf4,0x8c8987,0x46454a,0xd5cfc4,0xffffff,0x3e3b39],27)
 for y in [343,1718] {box(r(105,F(y),870,6),0,col(0x363537,0.75))}
 c.restoreGState()
 box(body.insetBy(dx:8,dy:8),106,col(0x1e1e21))
 box(body.insetBy(dx:11,dy:11),103,col(0x020204))
 let display=r(128,208,824,1656)
 c.saveGState();NSBezierPath(roundedRect:display,xRadius:91,yRadius:91).addClip()
 let source=load(base+file)
 let panel=source.cropping(to:CGRect(x:x,y:0,width:w,height:source.height))!
 let screen=r(128,286,824,1578)
 grad(r(128,208,824,81),[0x0d1828,0x172b42])
 centerText("9:41",294,250,32,0xffffff)
 for k in 0..<4 {box(r(730+F(k)*10,258-F(k)*5,7,6+F(k)*5),2,col(0xffffff))}
 for radius:F in [6,14,22] {
 c.setStrokeColor(col(0xffffff).cgColor);c.setLineWidth(4.5);c.setLineCap(.round)
 c.addArc(center:CGPoint(x:796,y:1656),radius:radius,startAngle:0.79,endAngle:2.35,clockwise:false);c.strokePath()
 }
 box(r(830,240,45,23),6,col(0xced8e2))
 box(r(832,242,41,19),4,col(0x14283c))
 box(r(835,245,34,13),2,col(0xffffff))
 box(r(877,248,3,7),1,col(0xffffff))
 c.draw(panel,in:screen)

 box(r(418,224,244,64),32,col(0x010103))
 box(r(604,238,36,36),18,col(0x0e0e14))
 box(r(610,244,24,24),12,col(0x141d2a))
 box(r(613,247,18,18),9,col(0x030615))
 box(r(617,248,8,5),2,col(0x465180,0.68))
 if i<3 {

 let tile=r(551,1689,372,138)
 c.saveGState();NSBezierPath(roundedRect:tile,xRadius:50,yRadius:50).addClip()
 grad(tile,[0xfff9ea,0xf8d9af])
 c.draw(load(root+"drawable-nodpi/item_open_book.png"),in:r(569,1705,116,106))
 centerText("Слово",794,1757,49,0x002817);c.restoreGState()
 }
 c.restoreGState()
 box(r(485,194,110,5),2.5,col(0x333842))
 let img=c.makeImage()!;posters.append(img);try save(img,"upload/"+name)
}
let overview=canvas(1116,1308)
overview.setFillColor(col(0x101725).cgColor);overview.fill(CGRect(x:0,y:0,width:1116,height:1308))
for (i,p) in posters.enumerated(){overview.draw(p,in:CGRect(x:9+(i%3)*369,y:9+(1-i/3)*650,width:360,height:640))}
try save(overview.makeImage()!,"preview")
