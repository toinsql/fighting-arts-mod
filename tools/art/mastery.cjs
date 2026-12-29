// Original pixel art for the full-screen mastery book. Run with Node 22+.
const fs=require('node:fs'), z=require('node:zlib'), path=require('node:path');
const dir=path.join(__dirname,'../../src/main/resources/assets/fightingarts/textures/gui');
let seed=48251;
function random(){seed=seed*16807%2147483647;return seed/2147483647}
function number(n){let b=Buffer.alloc(4);b.writeUInt32BE(n);return b}
function chunk(k,v){let b=Buffer.concat([Buffer.from(k),v]);return Buffer.concat([number(v.length),b,number(z.crc32(b))])}
function canvas(w,h) {
    const pixels=Buffer.alloc(h*(w*4+1));
    function dot(x,y,c,a=255){
        x=Math.round(x);y=Math.round(y);
        if(x<0||y<0||x>=w||y>=h)return;
        const i=y*(4*w+1)+1+4*x;
        const old=pixels[i+3]*(1-a/255);
        for(let k=0;k<3;k++)pixels[i+k]=Math.round((pixels[i+k]*old+((c>>(16-8*k))&255)*a)/(a+old));
        pixels[i+3]=Math.round(old+a);
    }
    function rect(x,y,w,h,c,a){for(let i=0;i<w;i++)for(let j=0;j<h;j++)dot(x+i,y+j,c,a)}
    function save(name){
        fs.writeFileSync(path.join(dir,name+'.png'),Buffer.concat([Buffer.from('89504e470d0a1a0a','hex'),
            chunk('IHDR',Buffer.concat([number(w),number(h),Buffer.from([8,6,0,0,0])])),
            chunk('IDAT',z.deflateSync(pixels)),chunk('IEND',Buffer.alloc(0))]));
    }
    return {dot,rect,save};
}
function sky() {
    const {dot,rect,save}=canvas(640,360);
    for(let y=0;y<360;y++)for(let x=0;x<640;x++){
        const t=Math.pow(y/360,2);
        dot(x,y,0x080d20);
        dot(x,y,0x544985,Math.round(t*220));
        const glow=Math.exp(-(((x-260)/330)**2+((y-289)/54)**2));
        dot(x,y,0xff996b,Math.round(158*glow+random()*6));
    }
    for(let i=0;i<600;i++){
        const x=random()*640,y=random()*265;
        dot(x,y,0xffe3b3,random()*130+35);
        if(i%36==0){rect(x-1,y,3,1,0xffdc96,95);rect(x,y-2,1,5,0xffedbb,90)}
    }
    for(let i=0;i<170;i++){
        const x=random()*640,y=200+random()*98;
        for(let j=0;j<5;j++)rect(x+random()*38,y+random()*5,random()*60,1,0xe0acc0,random()*14);
    }
    function pine(x,y,s,c){
        rect(x,y-s,1,s,c);
        for(let j=2;j<s*.88;j++){
            const r=(j*.14+1)*(.6+random()*.6);
            rect(x-r,y-s+j,2*r,1,c);
        }
    }
    for(let l=0;l<4;l++){
        const c=[0x393753,0x272841,0x181c35,0x0a1022][l];
        let dy=0;
        for(let x=0;x<640;x++){
            dy=.93*dy+(random()-.5)*4;
            const y=Math.round(265+l*27+Math.sin(x/54+l*2)*15+Math.sin(x/19+l)*6+dy
                -Math.pow(Math.abs(x-320)/320,4)*(58+l*14));
            rect(x,y,1,360-y,c);
            if(l>=2 && random()<.28)pine(x,y+3,4+random()*(l===2?9:23),c);
        }
        if(l<3)for(let k=0;k<21;k++)rect(0,269+l*27+k,640,1,0xffb590,k*1.7);
    }
    // A distant lantern-lit pagoda on the eastern ridge.
    const ink=0x0a1022;
    rect(477,320,24,40,ink);rect(489,278,1,29,ink);
    for(let i=0;i<3;i++){
        let r=15+i*4,y=298+i*15;
        rect(489-r*.58,y-3,r*1.16,22,ink);
        for(let j=-2;j<=2;j++)rect(488+j*4,y+5,2,5,0xe39c63,random()*120+70);
        for(let j=-r;j<=r;j++){
            const b=1-Math.abs(j)/r, u=y-10*b*b-(b<.19?4*(1-b/.19):0);
            rect(489+j,u,1,y+3-u,ink);
            dot(489+j,u,0xa77a79);
        }
    }
    for(let i=0;i<32;i++)pine(431+random()*119,356,10+random()*22,ink);
    save('mastery_sky');
}
function spiral() {
    const {dot,save}=canvas(384,384);
    function point(t,offset=0) {
        const a=t*12.8-.9, r=46+128*t+offset;
        return [192+r*Math.cos(a),192+r*Math.sin(a)];
    }
    for(let y=0;y<384;y++)for(let x=0;x<384;x++){
        const r=Math.hypot(x-192,y-192);
        dot(x,y,0x76a1dd,Math.round(68*Math.exp(-((r/112)**2))));
        if(r<48)dot(x,y,0x0a1022,244);
        if(Math.abs(r-49)<1||Math.abs(r-55)<.55)dot(x,y,0xffdb91,194);
        if(Math.abs(r-60)<2 && Math.cos(Math.atan2(y-192,x-192)*64)>.8)dot(x,y,0xffda90,174);
    }
    for(let i=0;i<4400;i++){
        const t=random(), [x,y]=point(t,(random()-.5)*random()*43);
        dot(x,y,i%3?0xffd990:0x97ceff,random()*116+10);
    }
    for(let n=-6;n<=6;n++){
        for(let i=0;i<2500;i++){
            const t=i/2500, [x,y]=point(t,n);
            const glow=Math.pow(Math.sin(Math.PI*t),.6);
            dot(x,y,n==0?0xffedba:0xf1b05e,glow*(n==0?225:n==2?105:30/(1+Math.abs(n))));
        }
    }
    for(let i=0;i<15;i++) {
        const [x,y]=point(.075+i*.061);
        const r=i%3===1?8:3;
        for(let j=-r;j<=r;j++)for(let k=-r;k<=r;k++)
            if(Math.sqrt(Math.abs(j)) + Math.sqrt(Math.abs(k)) <= Math.sqrt(r)+.3)
                dot(x+j,y+k,0xffe2a7,255-10*Math.abs(j+k));
    }
    save('mastery_spiral');
}
sky();spiral();
