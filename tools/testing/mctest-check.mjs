import assert from 'node:assert/strict';
import { writeFile } from 'node:fs/promises';
import { resolve } from 'node:path';
import { setTimeout as sleep } from 'node:timers/promises';

const [port, directory, minecraftVersion, neoForgeVersion] = process.argv.slice(2);
const report = { checks: [] };
const url = 'ws://127.0.0.1:' + Number(port) + '/';

function socketReady() {
    const socket = new WebSocket(url);
    return new Promise((resolve, reject) => {
        const timeout = setTimeout(() => { socket.close(); reject(new Error('WebSocket timeout')); }, 2000);
        socket.addEventListener('open', () => { clearTimeout(timeout); resolve(socket); }, { once: true });
        socket.addEventListener('error', () => { clearTimeout(timeout); reject(new Error('WebSocket unavailable')); }, { once: true });
    });
}

async function call(socket, id, method, params, timeoutMs) {
    return new Promise((resolve, reject) => {
        const finish = (error, value) => {
            clearTimeout(timer);
            socket.removeEventListener('message', message);
            socket.removeEventListener('close', closed);
            if (error) reject(error);
            else resolve(value);
        };
        const message = ({ data }) => {
            const response = JSON.parse(data);
            if (response.id === id) finish(response.error && new Error(method + ': ' + response.error.message), response.result);
        };
        const closed = () => finish(new Error(method + ': socket closed'));
        const timer = setTimeout(() => finish(new Error(method + ': timeout')), timeoutMs);
        socket.addEventListener('message', message);
        socket.addEventListener('close', closed);
        socket.send(JSON.stringify({ id, method, params }));
    });
}

let socket;
let owned = false;
let id = 0;
const request = (method, params = {}, timeout = 15000) => call(socket, ++id, method, params, timeout);
try {
    let status;
    const deadline = Date.now() + 360000;
    while (Date.now() < deadline) {
        try {
            socket ??= await socketReady();
            status = await request('status', {}, 2500);
            if (status.gameDir) {
                assert.equal(resolve(status.gameDir).toLowerCase(), resolve(directory).toLowerCase(), 'unexpected game directory');
                owned = true;
            }
            if (owned && status.state === 'title') break;
        } catch (error) {
            if (error instanceof assert.AssertionError) throw error;
            socket?.close();
            socket = undefined;
        }
        await sleep(750);
    }
    assert.equal(status?.state, 'title', 'client never reached title');
    assert.equal(status.minecraftVersion, minecraftVersion);
    assert.equal(status.loaderVersion, neoForgeVersion);
    assert.ok(status.mods.some(mod => mod.id === 'fightingarts'), 'Fighting Arts mod missing');
    const bridge = status.mods.find(mod => mod.id === 'mctest');
    assert.ok(bridge, 'MCTest mod missing');
    report.runtime = { minecraft: status.minecraftVersion, neoForge: status.loaderVersion, mctest: bridge.version, pid: status.pid };
    report.checks.push('status and loader');

    const world = { name: 'FA MCTest', confirmPrompts: true, timeoutMs: 90000 };
    await request('world.join', world, 95000);
    assert.equal((await request('status')).state, 'in-world');
    const previous = await request('player');
    assert.ok(previous.uuid && Number.isFinite(previous.health));
    report.checks.push('join copied world and query player');

    await request('world.leave', { timeoutMs: 30000 }, 35000);
    assert.equal((await request('status')).state, 'title');
    await request('world.join', world, 95000);
    const current = await request('player');
    assert.equal(current.uuid, previous.uuid);
    assert.equal(current.dimension, previous.dimension);
    report.checks.push('disconnect and rejoin same player and dimension');
    report.screenshot = (await request('screenshot', { name: 'fa-mctest-rejoined', maxSize: 640 })).path;
    assert.ok(report.screenshot, 'capture path missing');
    report.checks.push('capture after reconnect');
    report.status = 'pass';
} catch (error) {
    report.status = 'fail';
    report.reason = error.message;
    process.exitCode = 1;
} finally {
    if (owned && socket?.readyState === WebSocket.OPEN) {
        try {
            assert.equal((await request('quit', {}, 5000)).quitting, true);
            report.checks.push('graceful quit requested');
        } catch (error) {
            report.status = 'fail';
            report.reason ??= error.message;
            process.exitCode = 1;
        }
    }
    socket?.close();
    await writeFile(resolve(directory, 'report.json'), JSON.stringify(report, null, 2) + '\n');
    console.log(JSON.stringify({ status: report.status, checks: report.checks, reason: report.reason }));
}
