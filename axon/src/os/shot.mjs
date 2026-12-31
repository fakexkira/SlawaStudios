// One picture of the screen, only when asked with /see.
import { mkdtempSync, readFileSync, rmSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { run } from './run.mjs';
const PS = f => `Add-Type -AssemblyName System.Windows.Forms,System.Drawing; $b=[Windows.Forms.Screen]::PrimaryScreen.Bounds; $i=New-Object Drawing.Bitmap $b.Width,$b.Height; $g=[Drawing.Graphics]::FromImage($i); $g.CopyFromScreen($b.Location,[Drawing.Point]::Empty,$b.Size); $k=[Math]::Min(1,1568/[Math]::Max($b.Width,$b.Height)); $o=New-Object Drawing.Bitmap $i,([int]($b.Width*$k)),([int]($b.Height*$k)); $o.Save('${f.replace(/'/g, "''")}',[Drawing.Imaging.ImageFormat]::Png)`;
export async function shot() {
  const dir = mkdtempSync(join(tmpdir(), 'axon-')), f = join(dir, 's.png');
  const ways = process.platform === 'win32' ? [['powershell.exe', ['-NoProfile', '-Command', PS(f)]]] : process.platform === 'darwin' ? [['screencapture', ['-x', f]], ['sips', ['-Z', '1568', f]]]
    : [['grim', [f]], ['gnome-screenshot', ['-f', f]], ['spectacle', ['-bno', f]], ['scrot', [f]], ['maim', [f]], ['import', ['-window', 'root', f]], ['ffmpeg', ['-v', 'error', '-y', '-f', 'x11grab', '-i', process.env.DISPLAY || ':0', '-frames:v', '1', f]]];
  try {
    for (const [c, a] of ways) { await run(c, a, 9000); if (process.platform !== 'linux') continue; try { if (readFileSync(f).length > 100) break; } catch { /* try the next one */ } }
    return { media_type: 'image/png', data: readFileSync(f).toString('base64') };
  } finally { rmSync(dir, { recursive: true, force: true }); }
}
