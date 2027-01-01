const {contextBridge,ipcRenderer}=require('electron');
contextBridge.exposeInMainWorld('RepasPC',{pageOk:b=>ipcRenderer.send('ok',b),checkUpdate:b=>ipcRenderer.send('check',b),restart:()=>ipcRenderer.send('restart'),linked:()=>ipcRenderer.sendSync('linked'),pair:()=>ipcRenderer.invoke('pair'),unpair:()=>ipcRenderer.send('unpair'),openDownload:()=>ipcRenderer.send('dl')});
