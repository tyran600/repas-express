// Synchro côté PC : répond au téléphone sur le réseau local. Même format que Sync.java.
const net=require('net'),dgram=require('dgram'),crypto=require('crypto'),fs=require('fs'),path=require('path'),os=require('os');
module.exports=({dir,port=47615,get,put})=>{
  const file=path.join(dir,'synchro.json'); let key=null,tcp=null,udp=null;
  try{ const k=JSON.parse(fs.readFileSync(file,'utf8')).key; if(/^[0-9a-f]{32}$/.test(k)) key=Buffer.from(k,'hex'); }catch(e){}
  const seal=m=>{const iv=crypto.randomBytes(12),c=crypto.createCipheriv('aes-128-gcm',key,iv),e=Buffer.concat([c.update(m),c.final()]);return Buffer.concat([iv,e,c.getAuthTag()]);};
  const open=b=>{const d=crypto.createDecipheriv('aes-128-gcm',key,b.subarray(0,12));d.setAuthTag(b.subarray(b.length-16));return Buffer.concat([d.update(b.subarray(12,b.length-16)),d.final()]);};
  const id=()=>crypto.createHash('sha256').update(key).digest('hex').slice(0,16);
  async function answer(b){ const q=JSON.parse(open(b).toString('utf8')); let r={}; if(q.op==='get') r=await get(); else if(q.op==='put') r={ok:await put(String(q.rev),String(q.state))}; return seal(Buffer.from(JSON.stringify(r),'utf8')); }
  function start(){ if(tcp||!key) return Promise.resolve();
    tcp=net.createServer(s=>{ let a=[],n=0,busy=false; s.setTimeout(15000,()=>s.destroy()); s.on('error',()=>{});
      s.on('data',d=>{ if(busy) return; a.push(d); n+=d.length; if(n<4) return; const b=Buffer.concat(a),l=b.readUInt32BE(0); if(l<28||l>8000000) return s.destroy(); if(n<4+l){ a=[b]; return; }
        busy=true; answer(b.subarray(4,4+l)).then(r=>{const h=Buffer.alloc(4);h.writeUInt32BE(r.length);s.end(Buffer.concat([h,r]));}).catch(()=>s.destroy()); }); });
    udp=dgram.createSocket({type:'udp4',reuseAddr:true}); udp.on('error',()=>{}); udp.on('message',(m,f)=>{ if(key&&m.toString()==='REPAS?'+id()) udp.send('REPAS!'+id(),f.port,f.address); }); udp.bind(port);
    return new Promise(k=>{ tcp.once('error',()=>{tcp=null;k();}); tcp.listen(port,'0.0.0.0',()=>k()); }); }
  function stop(){ if(tcp){tcp.close();tcp=null;} if(udp){try{udp.close();}catch(e){}udp=null;} }
  const ips=()=>Object.values(os.networkInterfaces()).flat().filter(i=>i&&i.family==='IPv4'&&!i.internal&&!i.address.startsWith('169.254.')).map(i=>i.address).sort((a,b)=>b.startsWith('192.168.')-a.startsWith('192.168.')).slice(0,4);
  return { start, stop, linked:()=>!!key,
    async pair(){ if(!key){ key=crypto.randomBytes(16); fs.writeFileSync(file,JSON.stringify({key:key.toString('hex')})); } await start(); const t=`REPAS1|${key.toString('hex')}|${port}|${ips().join(',')}`; const q=require('./qrcode.js')(0,'M'); q.addData(t); q.make(); return {text:t,svg:q.createSvgTag({cellSize:5,margin:0,scalable:true})}; },
    unpair(){ stop(); key=null; try{fs.unlinkSync(file);}catch(e){} } };
};
