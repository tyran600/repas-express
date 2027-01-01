const {app,BrowserWindow,Menu,ipcMain,net,shell}=require('electron'),path=require('path');
if(!app.requestSingleInstanceLock()) app.quit();
else {
  let w; Menu.setApplicationMenu(null);
  app.on('second-instance',()=>{ if(w){ if(w.isMinimized()) w.restore(); w.focus(); } });
  app.whenReady().then(()=>{
    const maj=require('./maj.js')({dir:app.getPath('userData'),asset:path.join(__dirname,'index.html'),assetBuild:10,pc:10,base:'https://raw.githubusercontent.com/tyran600/repas-express/main/',fetch:(u,o)=>net.fetch(u,o)});
    w=new BrowserWindow({width:1240,height:820,minWidth:420,minHeight:560,backgroundColor:'#0b0b0e',title:'Repas Express',icon:path.join(__dirname,'icon.ico'),webPreferences:{contextIsolation:true,sandbox:true,nodeIntegration:false,preload:path.join(__dirname,'preload.js')}});
    w.webContents.setWindowOpenHandler(()=>({action:'deny'})); w.webContents.on('will-navigate',e=>e.preventDefault());
    ipcMain.on('ok',()=>maj.ok());
    ipcMain.on('check',async(e,b)=>{ const r=await maj.check(b); if(!w.isDestroyed()) w.webContents.executeJavaScript(`window.onUpdate&&onUpdate('${r}')`); });
    ipcMain.on('restart',()=>w.loadFile(maj.page()));
    ipcMain.on('dl',()=>shell.openExternal('https://github.com/tyran600/repas-express'));
    const js=c=>w.webContents.executeJavaScript(c);
    const sync=require('./sync.js')({dir:app.getPath('userData'),get:()=>js('syncGet()'),put:(r,t)=>js(`syncPut(${JSON.stringify(r)},${JSON.stringify(t)})`)});
    ipcMain.on('linked',e=>{e.returnValue=sync.linked();}); ipcMain.handle('pair',()=>sync.pair()); ipcMain.on('unpair',()=>sync.unpair());
    w.loadFile(maj.page()); sync.start();
  });
  app.on('window-all-closed',()=>app.quit());
}
