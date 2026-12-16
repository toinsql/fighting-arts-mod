// Native 16 px artwork. Flow HighwoodStudy/scene-01 was a composition study only.
const fs=require('node:fs'), z=require('node:zlib'), path=require('node:path');
const dir=path.join(__dirname,'../src/main/resources/assets/fightingarts/textures');
const pixels=new Uint32Array(64*64);
const ink=0x14291f, pine=0x287455, leaf=0x91ce67, sun=0xffcf69, cream=0xfff1cb;
function icon(n,paint) {
    const m=new Map();
    const plot=(x,y,c)=>{if(x>=0&&x<16&&y>=0&&y<16)m.set(Math.round(y)*16+Math.round(x),c)};
    function line(x,y,u,v,c) {
        let steps=Math.max(1,Math.ceil(Math.hypot(u-x,v-y)*2));
        for(let i=0;i<=steps;i++)plot(x+(u-x)*i/steps,y+(v-y)*i/steps,c);
    }
    paint(plot,line);
    const paintAt=(x,y,c)=>{pixels[(Math.floor(n/4)*16+y)*64+n%4*16+x]=c*256+255};
    for(let [k] of m)for(const [dx,dy] of [[1,0],[0,1],[-1,0],[0,-1]]){
        let x=k%16+dx,y=(k>>4)+dy;
        if(x>=0&&x<16&&y>=0&&y<16)paintAt(x,y,ink);
    }
    for(let [k,c] of m)paintAt(k%16,k>>4,c);
}
icon(0,(p,l)=>{
    for(let i=0;i<3;i++){
        l(6+i*2,6+i,9+i*2,2+i,0xbb8d58);l(8+i*2,3+i,10+i*2,1+i,cream);
        p(10+i*2,2+i,0xc3ad8a);
    }
    l(6,12,11,12,0x8b492d);l(11,12,12,8,0x713c27);
    [0xe89756,0xc56b3e,0xb35835,0x9e472d,0x733321].forEach((c,i)=>l(1+i,10+i,7+i,4+i,c));
    l(5,5,10,10,0x652d22);l(6,4,11,9,0xeb9956);p(7,8,sun);p(6,7,cream);
});
icon(1,(p,l)=>{
    l(2,13,13,2,0xceb37b); l(2,13,3,8,0xaf622b);l(3,8,8,3,0xf4b960);l(8,3,13,2,0xac642d);
    for(let i of [0,3]) { l(3+i,8-i,1+i,6-i,pine);l(2+i,6-i,2+i,5-i,leaf);l(4+i,7-i,5+i,3-i,leaf); }
    l(4,4,12,12,cream);l(10,12,13,13,sun);l(13,13,12,10,sun);
});
icon(2,(p,l)=>{
    for(let s of [-1,1]) {
        let mid=s<0?7:8;
        for(let i=0;i<3;i++) {
            l(mid+s*(3-i),8+i*2,mid+s*(6-i),2+i*3,0xd8882f);
            l(mid+s*(3-i),7+i*2,mid+s*(6-i),2+i*3,sun);
            l(mid,4+i*3,mid+s*(2+i),6+i*3,i==0?cream:leaf);
        }
    }
    l(7,2,7,13,cream);l(8,3,8,14,sun);
});
function arrow(l,x,y,u,v,c) {
    l(x,y,u,v,c);let a=Math.atan2(y-v,x-u);
    for(let s of [-1,1])l(u,v,u+2.6*Math.cos(a+s*.7),v+2.6*Math.sin(a+s*.7),c);
}
icon(3,(p,l)=>{for(let i of [-1,0,1])arrow(l,7+i,13,7+6*i,i?5:1,i?leaf:cream)});
icon(4,(p,l)=>{for(let i=0;i<6;i++) {let a=i*Math.PI/3;l(8+3*Math.cos(a),8+3*Math.sin(a),8+6*Math.cos(a),8+6*Math.sin(a),[sun,leaf,cream,0xec5732,0x8ccfff,0xb58aff][i])}});
icon(5,(p,l)=>{l(1,4,7,12,leaf);arrow(l,7,12,14,3,cream);l(3,14,11,14,sun)});
icon(6,(p,l)=>{l(5,10,11,4,sun);l(11,4,14,7,cream);l(11,4,8,1,cream);l(7,1,12,2,sun);l(12,2,14,7,sun);l(4,8,1,12,0xbe7e47);l(1,12,5,14,sun);l(5,14,8,11,cream)});
icon(7,(p,l)=>{for(let i=0;i<3;i++) arrow(l,5+i*4,1,2+i*4,10+(i%2)*4,i==1?cream:leaf)});
icon(8,(p,l)=>{for(let i=3;i<13;i++)l(i,12-Math.abs(7-i)*.5,i,8-Math.abs(i-7)%3,0xf55024);l(8,1,6,10,0xff8930);l(7,12,9,8,sun);p(7,11,cream)});
icon(9,(p,l)=>{for(let i=0;i<6;i++){let a=i*Math.PI/3;l(8,8,8+6*Math.cos(a),8+6*Math.sin(a),0x8ee4fd);p(8+4*Math.cos(a),8+4*Math.sin(a),cream)}});
icon(10,(p,l)=>{for(let i=0;i<3;i++){l(1+i,5+i*3,11-i,5+i*3,i==1?cream:leaf);l(11-i,5+i*3,13-i,3+i*3,leaf)}});
icon(11,(p,l)=>{l(10,1,4,8,0xb797ff);l(4,8,11,7,cream);l(11,7,5,14,0xe4bcff);l(9,3,7,7,cream)});
icon(12,(p,l)=>{for(let i=0;i<9;i++)l(7,8,7+6*Math.cos(i*.7),8+6*Math.sin(i*.7),0xff7242);l(6,8,9,7,cream);l(7,6,7,10,sun)});
icon(13,(p,l)=>{for(let i=0;i<8;i++){let a=i*Math.PI/4;l(8,8,8+6*Math.cos(a),8+6*Math.sin(a),0xd0dcd6);l(8+4*Math.cos(a),8+4*Math.sin(a),8+4*Math.cos(a+.785),8+4*Math.sin(a+.785),cream)}});
icon(14,(p,l)=>{for(let s of [-1,1]){l(1,8,7,8+s*4,leaf);l(7,8+s*4,14,8,leaf)}l(7,6,7,10,sun);p(8,7,cream)});
icon(15,(p,l)=>{for(let i of [0,3,6])l(1+i,11,6+i,6,leaf);arrow(l,3,13,13,2,sun);l(9,2,13,2,cream);l(13,2,13,6,cream)});
pixels[4095]=0xffffffff; // solid texel for the 3D geometry
function number(n){let b=Buffer.alloc(4);b.writeUInt32BE(n);return b}
function chunk(k,v){let b=Buffer.concat([Buffer.from(k),v]);return Buffer.concat([number(v.length),b,number(z.crc32(b))])}
function png(name,n) {
    const rows=Buffer.alloc(n*(4*n+1));
    let clear=0,opaque=0;
    for(let y=0;y<n;y++)for(let x=0;x<n;x++){
        let c=pixels[y*64+x];
        rows.writeUInt32BE(c,y*(4*n+1)+1+4*x);
        if(!c)clear++;else if((c&255)==255)opaque++;else throw Error('nonbinary alpha');
    }
    if(!clear||!opaque)throw Error('empty or opaque');
    const png=Buffer.concat([Buffer.from('89504e470d0a1a0a','hex'),chunk('IHDR',Buffer.concat([number(n),number(n),Buffer.from([8,6,0,0,0])])),chunk('IDAT',z.deflateSync(rows)),chunk('IEND',Buffer.alloc(0))]);
    fs.writeFileSync(path.join(dir,name+'.png'),png);
    console.log(name,n,clear,opaque,new Set(pixels).size-1,'atlas colors');
}
png('gui/highwood',64);
png('item/highwood_quiver',16);
