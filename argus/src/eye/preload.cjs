const { contextBridge, ipcRenderer } = require('electron');
contextBridge.exposeInMainWorld('argus', { on: f => ipcRenderer.on('eye', (_e, k, v) => f(k, v)), send: (k, v) => ipcRenderer.send('eye', k, v) });
