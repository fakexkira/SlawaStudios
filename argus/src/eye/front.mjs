// Which app is in front? Process name only: no window titles, no keystrokes, nothing stored.
import { spawn, execFile } from 'node:child_process';
const PS = `Add-Type -Namespace A -Name W -MemberDefinition '[DllImport("user32.dll")] public static extern IntPtr GetForegroundWindow(); [DllImport("user32.dll")] public static extern uint GetWindowThreadProcessId(IntPtr h, out uint p);'
while($true){ $p=0; [void][A.W]::GetWindowThreadProcessId([A.W]::GetForegroundWindow(),[ref]$p); $n=(Get-Process -Id $p -ErrorAction SilentlyContinue).ProcessName; [Console]::Out.WriteLine($n); [Console]::Out.Flush(); Start-Sleep -Milliseconds 2500 }`;
const run = (cmd, args) => new Promise(r => execFile(cmd, args, { timeout: 2000 }, (e, out) => r(e ? '' : out)));
export const tidy = n => { n = String(n).trim().replace(/\.exe$/i, ''); return /^(argus|electron|idle|explorer|dwm|lockapp|searchhost|shellexperiencehost)$/i.test(n) ? '' : ({ Code: 'VS Code', chrome: 'Chrome', msedge: 'Edge', firefox: 'Firefox', WindowsTerminal: 'the terminal', powershell: 'PowerShell', Discord: 'Discord' }[n] || n).slice(0, 40); };

export function watchFront(cb) {
  let timer, child, stop = false;
  if (process.platform === 'win32') {
    child = spawn('powershell.exe', ['-NoProfile', '-NonInteractive', '-Command', PS], { windowsHide: true, stdio: ['ignore', 'pipe', 'ignore'] });
    let buf = ''; child.on('error', () => {}); child.stdout.on('data', d => { buf += d; const l = buf.split(/\r?\n/); buf = l.pop(); if (l.length) cb(tidy(l.at(-1))); });
  } else {
    const look = process.platform === 'darwin'
      ? async () => { const id = (await run('lsappinfo', ['front'])).trim(); return id && (await run('lsappinfo', ['info', '-only', 'name', id])).match(/="(.*)"/)?.[1]; }
      : async () => { const id = (await run('xprop', ['-root', '_NET_ACTIVE_WINDOW'])).match(/0x[0-9a-f]+/)?.[0]; return id && (await run('xprop', ['-id', id, 'WM_CLASS'])).match(/"([^"]*)"\s*$/)?.[1]; };
    const tick = async () => { const n = await look(); if (stop) return; cb(tidy(n || '')); timer = setTimeout(tick, 2500); }; tick();
  }
  return () => { stop = true; clearTimeout(timer); child?.kill(); };
}
