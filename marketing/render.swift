// Run from the project root using swift marketing/render.swift
import AppKit
import CoreText
import Accelerate
let base = "docs/spec/Game_UI_Redesign/"
let out = "marketing/slova/"
let root = "app/src/main/res/"
let fontURL = URL(fileURLWithPath:root+"font/nunito_black.ttf")
let face = CGFont(CGDataProvider(url:fontURL as CFURL)!)!
CTFontManagerRegisterFontsForURL(fontURL as CFURL,.process,nil)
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
let icon=load(root+"drawable-nodpi/slova_sunset.png")
let labels=[("Собирайте","слова","Соединяйте буквы пальцем\nи решайте кроссворды"),
("Играйте","без спешки","Отдохните среди цветущих\nдеревьев. Таймера нет"),
("Тренируйте","память","Вспоминайте знакомые слова\nи находите новые"),
("Открывайте","миры","Из солнечной бухты\nв сад сакуры и к снежным пикам"),
("Следите","за успехами","Сколько слов вы сможете\nнайти без подсказок?"),
("Зарядка","для ума","Каждый день вас ждут\nновые задания и подарки")]
func background(_ c:CGContext,_ w:Int,_ h:Int,_ i:Int) {
 let rect=CGRect(x:0,y:0,width:w,height:h)
 let row=rows[i]
 let scene=load(base+"assets/backgrounds/"+row.6+".png")
 let factor=max(F(w)/F(scene.width),F(h)/F(scene.height))
 let sh=F(scene.height)*factor
 c.draw(scene,in:CGRect(x:0,y:(F(h)-sh)*0.46,width:F(w),height:sh))
 var src=vImage_Buffer(data:c.data!,height:UInt(h),width:UInt(w),rowBytes:c.bytesPerRow)
 let mem=UnsafeMutableRawPointer.allocate(byteCount:c.bytesPerRow*h,alignment:64)
 var dst=vImage_Buffer(data:mem,height:UInt(h),width:UInt(w),rowBytes:c.bytesPerRow)
 for k: UInt32 in [19,21] {
 vImageBoxConvolve_ARGB8888(&src,&dst,nil,0,0,k,k,nil,vImage_Flags(kvImageEdgeExtend))
 vImageBoxConvolve_ARGB8888(&dst,&src,nil,0,0,k,k,nil,vImage_Flags(kvImageEdgeExtend))
 }
 mem.deallocate()
 NSGradient(colors:[col(row.7,0.97),col(row.7,0.81),col(row.8,0.18)])!.draw(in:rect, angle:w==1080 && h==1920 ? -90 : -17)
}
func phone(_ c:CGContext,_ img:CGImage,_ x:F,_ y:F,_ height:F){
 let s=height/1702
 c.saveGState();c.translateBy(x:x,y:y);c.scaleBy(x:s,y:s)
 let body=CGRect(x:0,y:0,width:870,height:1702)
 let path=NSBezierPath(roundedRect:body,xRadius:114,yRadius:114)
 c.saveGState();c.setShadow(offset:CGSize(width:0,height:-12),blur:48,color:col(0x000e24,0.78).cgColor)
 col(0x141419).setFill();path.fill();c.restoreGState()
 path.addClip();c.draw(img,in:CGRect(x:-105,y:-33,width:1080,height:1920));c.restoreGState()
}
func label(_ c:CGContext,_ value:String,_ x:F,_ y:F,_ size:F,_ limit:F,_ color:Int,_ centered:Bool=false) {
 let line=CTLineCreateWithAttributedString(txt(value,size,color))
 let b=CTLineGetBoundsWithOptions(line,.useGlyphPathBounds)
 c.saveGState();c.translateBy(x:x,y:y);c.scaleBy(x:min(1,limit/b.width),y:1)
 c.setShadow(offset:CGSize(width:0,height: -size*0.045),blur:size*0.07,color:col(0x081038,0.58).cgColor)
 c.textMatrix = .identity;c.textPosition=CGPoint(x: centered ? -b.midX : -b.minX,y:0)
 CTLineDraw(line,c);c.restoreGState()
}
func badge(_ c:CGContext,_ x:F,_ y:F,_ d:F) {
 c.saveGState();let rect=CGRect(x:x,y:y,width:d,height:d)
 NSBezierPath(roundedRect:rect,xRadius:d*0.23,yRadius:d*0.23).addClip()
 c.draw(icon,in:rect);c.restoreGState()
}
func ornament(_ c:CGContext,_ i:Int,_ x:F,_ y:F,_ scale:F){
 c.saveGState();c.translateBy(x:x,y:y);c.scaleBy(x:scale,y:scale)
 for (xx,yy,d) in [(-173,85,13),(163,108,19),(128,-105,12),(-126,-95,17)] {
 c.saveGState();c.translateBy(x:F(xx),y:F(yy));c.scaleBy(x:F(d),y:F(d))
 c.move(to:CGPoint(x:0,y:1.3));for _ in 0..<4 {c.addQuadCurve(to:CGPoint(x:1,y:0),control:CGPoint(x:0.11,y:0.08));c.rotate(by: -F.pi/2)}
 c.setFillColor(col(0xfff6bd).cgColor);c.fillPath();c.restoreGState()
 }
 if i<3 {
 let letters=Array(["СОК","МИР","СНЕГ"][i])
 let d:F=letters.count==4 ? 106 : 132
 for (n,ch) in letters.enumerated(){
 c.saveGState()
 let pos=F(n)-F(letters.count-1)/2
 c.translateBy(x:pos*d*0.94,y:abs(pos)*18)
 c.rotate(by:pos*0.17)
 let tile=CGRect(x:-d/2,y:-d/2,width:d,height:d)
 c.setShadow(offset:CGSize(width:1,height:-12),blur:16,color:col(0x140b30,0.65).cgColor)
 box(tile.offsetBy(dx:0,dy:-10),d*0.23,col(0xb3621a))
 c.setShadow(offset:.zero,blur:0,color:nil)
 box(tile,d*0.23,col(0xfffdf3))
 NSBezierPath(roundedRect:tile.insetBy(dx:3,dy:3),xRadius:d*0.21,yRadius:d*0.21).addClip()
 grad(tile,n==1 ? [0xfff899,0xffd419,0xffab00] : [0xffffff,0xffecd3,0xffcd8d])
 label(c,String(ch),0,-d*0.26,d*0.74,d*0.78,0x003528,true)
 c.restoreGState()
 }
 } else {
 c.setShadow(offset:CGSize(width:0,height:-10),blur:17,color:col(0x100611,0.45).cgColor)
 c.draw(load(basePath(i)),in:CGRect(x:-155,y:-155,width:310,height:310))
 }
 c.restoreGState()
}
let ic=canvas(256,256);ic.draw(icon,in:CGRect(x:0,y:0,width:256,height:256))
try NSBitmapImageRep(cgImage:ic.makeImage()!).representation(using:.png,properties:[:])!.write(to:URL(fileURLWithPath:out+"icon.png"))
var thumbs=[CGImage]()
for i in rows.indices {
 let id="A0"+String(i+1)
 let original=load(out+"RuStore/"+rows[i].0+".jpg")
 let (a,b,_)=labels[i]
 for (dir,w,h) in [("1x1",1080,1080),("4x5",1080,1350),("16x9",1920,1080),("9x16",1080,1920),("no-text",1080,1080)] {
 let c=canvas(w,h)
 background(c,w,h,i)
 let wide=w==1920
 let tall=h==1350
 if dir=="no-text" {
 phone(c,original,278,28,1024)
 } else if h==1920 {
 phone(c,original,139,32,1568)
 badge(c,443,1744,76);label(c,"Слова",541,1758,63,230,0xffffff)
 label(c,rows[i].1+rows[i].2,540,1647,94,990,0xffe142,true)
 } else {
 let left:F=wide ? 130 : 43
 let area:F=wide ? 934 : 468
 let base:F=tall ? 855 : (wide ? 673 : 673)
 let size:F=wide ? 151 : 95
 let d:F=wide ? 126 : 95
 phone(c,original,wide ? 1205 : 543,tall ? 180 : 49,982)
 badge(c,left,base+(wide ? 194 : 166),d)
 label(c,"Слова",left+d+24,base+(wide ? 226 : 189),wide ? 80 : 62,area-d-24,0xffffff)
 label(c,a,left,base,size,area,0xffffff)
 label(c,b,left,base-size*1.03,size,area,0xffe142)
 ornament(c,i,left+area/2,tall ? 312 : (wide ? 241 : 228),wide ? 1.36 : 1)
 }
 let result=c.makeImage()!
 try save(result,dir+"/"+id+"-\(w)x\(h)")
 if dir=="1x1" { thumbs.append(result) }
 }
}
func basePath(_ n:Int)->String{base+"assets/icons/"+["hint_letter","extra_words","coin","worlds","trophy","gift"][n]+".png"}
let preview=canvas(1350,900)
for (i,img) in thumbs.enumerated(){preview.draw(img,in:CGRect(x:i%3*450,y:(1-i/3)*450,width:450,height:450))}
try save(preview.makeImage()!,"ads-preview")
