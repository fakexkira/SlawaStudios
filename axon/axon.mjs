#!/usr/bin/env node
// Wakes AXON, or brings back its control terminal if it is already awake.
import { spawn } from 'node:child_process';
import { join } from 'node:path';
import { BusClient } from './src/shared/bus.mjs';
const knock = new BusClient('knock');
knock.on('up', () => { knock.send({ t: 'open' }); setTimeout(() => process.exit(0), 300); });
knock.on('down', () => { spawn(process.execPath, [join(import.meta.dirname, 'src', 'core', 'hub.mjs')], { detached: true, stdio: 'ignore', windowsHide: true }).unref(); console.log('AXON is waking up.'); setTimeout(() => process.exit(0), 200); });
knock.start();
