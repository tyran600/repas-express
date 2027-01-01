const {contextBridge,ipcRenderer}=require('electron');
contextBridge.exposeInMainWorld('RepasPC',{pageOk:b=>ipcRenderer.send('ok',b),checkUpdate:b=>ipcRenderer.send('check',b),restart:()=>ipcRenderer.send('restart'),openDownload:()=>ipcRenderer.send('dl')});
