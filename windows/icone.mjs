import * as R from 'resedit'; import fs from 'fs';
const e=R.NtExecutable.from(fs.readFileSync('win/app/electron.exe'),{ignoreCert:true}),r=R.NtExecutableResource.from(e);
const g=R.Resource.IconGroupEntry.fromEntries(r.entries)[0];
R.Resource.IconGroupEntry.replaceIconsForResource(r.entries,g.id,g.lang,R.Data.IconFile.from(fs.readFileSync('icon.ico')).icons.map(i=>i.data));
const v=R.Resource.VersionInfo.fromEntries(r.entries)[0],l=v.getAllLanguagesForStringValues()[0];
v.setStringValues(l,{ProductName:'Repas Express',FileDescription:'Repas Express',CompanyName:'Repas Express',OriginalFilename:'Repas Express.exe',InternalName:'Repas Express'});v.setFileVersion(1,0,0,0,l.lang);v.setProductVersion(1,0,0,0,l.lang);v.outputToResourceEntries(r.entries);
r.outputResource(e);fs.writeFileSync('win/app/Repas Express.exe',Buffer.from(e.generate()));fs.unlinkSync('win/app/electron.exe');
