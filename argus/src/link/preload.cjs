const { contextBridge, ipcRenderer } = require('electron');
contextBridge.exposeInMainWorld('link', { on: f => ipcRenderer.on('link', (_e, m) => f(m)), send: m => ipcRenderer.send('link', m) });
