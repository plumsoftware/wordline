import AppKit
import CoreText
let base = "docs/spec/Game_UI_Redesign/"
let out = "docs/rustore/promo-v3/"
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
 box(body,88,col(0x101421));c.restoreGState()
 for (xx,yy,hh) in [(98,501,82),(98,622,82),(974,644,143)] {box(r(F(xx),F(yy),9,F(hh)),4,col(0x273440))}
 c.saveGState(); NSBezierPath(roundedRect:body,xRadius:88,yRadius:88).addClip()
 grad(body,[0x141a29,0xf5fbff,0x8394ae,0x2a3446,0x5d6e80,0xffffff,0x101521],15)
 c.restoreGState()
 box(body.insetBy(dx:4,dy:4),84,col(0x101522))
 box(body.insetBy(dx:8,dy:8),80,col(0x030507))
 let display=r(128,208,824,1656)
 c.saveGState();NSBezierPath(roundedRect:display,xRadius:65,yRadius:65).addClip()
 let source=load(base+file)
 let panel=source.cropping(to:CGRect(x:x,y:0,width:w,height:source.height))!
 c.draw(panel,in:display)
 if i<3 {
 let tile=r(551,1680,372,144)
 c.saveGState();NSBezierPath(roundedRect:tile,xRadius:50,yRadius:50).addClip()
 grad(tile,[0xfff9ea,0xf8d9af])
 c.draw(load(root+"drawable-nodpi/item_open_book.png"),in:r(569,1697,116,111))
 centerText("Слово",794,1751,49,0x002817);c.restoreGState()
 }
 c.restoreGState()
 box(r(485,194,110,5),2.5,col(0x333842))
 let img=c.makeImage()!;posters.append(img);try save(img,"upload/"+name)
}
let overview=canvas(1116,1308)
overview.setFillColor(col(0x101725).cgColor);overview.fill(CGRect(x:0,y:0,width:1116,height:1308))
for (i,p) in posters.enumerated(){overview.draw(p,in:CGRect(x:9+(i%3)*369,y:9+(1-i/3)*650,width:360,height:640))}
try save(overview.makeImage()!,"preview")
