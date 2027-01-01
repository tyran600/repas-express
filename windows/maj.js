// Mises à jour : page prise sur GitHub, SHA-256 vérifié, retour à la page d'origine si la nouvelle ne démarre pas.
const fs=require('fs'),path=require('path'),crypto=require('crypto');
module.exports=({dir,asset,assetBuild,pc,base,fetch})=>{
  const st=path.join(dir,'maj.json'),pg=path.join(dir,'page.html');
  const rd=()=>{try{return JSON.parse(fs.readFileSync(st,'utf8'));}catch(e){return {};}}, wr=o=>fs.writeFileSync(st,JSON.stringify({...rd(),...o}));
  const get=async f=>{const r=await fetch(base+f+'?t='+Date.now(),{cache:'no-store'});if(!r.ok)throw new Error(r.status);return Buffer.from(await r.arrayBuffer());};
  return {
    page(){ const s=rd(); if(s.build>assetBuild&&s.build!==s.bad&&fs.existsSync(pg)){ if((s.tries||0)>=2)wr({bad:s.build,tries:0}); else{wr({tries:(s.tries||0)+1});return pg;} } return asset; },
    ok(){ wr({tries:0}); },
    async check(cur){ try{ const v=JSON.parse(await get('version.json')); if((v.pc||0)>pc)return 'app'; if(!(v.build>cur)||v.build===rd().bad)return 'none';
      const p=await get('index.html'); if(crypto.createHash('sha256').update(p).digest('hex')!==v.sha256)return 'error';
      fs.writeFileSync(pg+'.tmp',p);fs.renameSync(pg+'.tmp',pg);wr({build:v.build,tries:0});return 'ready'; }catch(e){return 'error';} }
  };
};
