const fs = require('node:fs');
const path = require('node:path');
const os = require('node:os');
const { execFileSync } = require('node:child_process');
const { isDeepStrictEqual } = require('node:util');

const assets = path.join(__dirname, '../src/main/resources/assets/fightingarts');
const read = file => JSON.parse(fs.readFileSync(file, 'utf8'));
const animationFile = (root, style) => path.join(root, 'animations', style + '.json');
const styleFile = (root, style, kind) => path.join(root, 'styles', style + '_' + kind + '.json');
const styles = ['santoryu', 'enxada', 'matter', 'kungfu', 'arco'];

function requireAsset(condition, message) {
    if (!condition) throw new Error(message);
}

function finite(value, name) {
    if (typeof value === 'number') requireAsset(Number.isFinite(value), 'nonfinite ' + name);
    if (value && typeof value === 'object') {
        for (const [key, child] of Object.entries(value)) finite(child, name + '.' + key);
    }
}

function verifyPackaged(style) {
    const data = read(animationFile(assets, style));
    const clips = Object.keys(data.animations).filter(id => !/_(upper|legs)$/.test(id));
    requireAsset(clips.length > 0 && Object.keys(data.animations).length === clips.length * 3, style + ' mask count');
    for (const id of clips) {
        const full = data.animations[id];
        const upper = data.animations[id + '_upper'];
        const legs = data.animations[id + '_legs'];
        requireAsset(upper && legs, 'missing masks ' + id);
        const length = full.animation_length;
        requireAsset(Number.isFinite(length) && length >= 0, 'invalid duration ' + id);
        requireAsset([upper, legs].every(part => part.animation_length === length && part.loop === full.loop),
            'mask duration or loop ' + id);
        const partition = { ...upper.bones, ...legs.bones };
        requireAsset(Object.keys(upper.bones).length + Object.keys(legs.bones).length === Object.keys(partition).length
            && isDeepStrictEqual(full.bones, partition), 'mask partition ' + id);
    }
    finite(data, style);
    const rig = read(styleFile(assets, style, 'rig'));
    finite(rig, style + ' rig');
    const groups = new Set(rig.groups.map(group => group.name));
    for (const group of rig.groups) {
        requireAsset(!group.parent || groups.has(group.parent), 'missing group parent ' + group.name);
    }
    if (style === 'santoryu') {
        for (const cube of rig.cubes) requireAsset(groups.has(cube.parent), 'missing cube parent ' + cube.name);
        for (const locator of Object.values(rig.sword_attachments)) {
            requireAsset(groups.has(locator.modelBone) && groups.has(locator.adjustment), 'missing attachment locator');
        }
        const png = fs.readFileSync(path.join(assets, rig.texture));
        requireAsset(png.toString('hex', 0, 8) === '89504e470d0a1a0a' && png[25] === 6, 'texture not RGBA PNG');
    } else {
        const timing = read(styleFile(assets, style, 'timing'));
        requireAsset(Object.keys(timing).length > 0, style + ' missing timing entries');
        for (const [name, seconds] of Object.entries(timing)) {
            requireAsset(data.animations['fa_' + name]?.animation_length === seconds, style + ' timing ' + name);
        }
    }
    console.log('PASS ' + style + ': ' + clips.length + ' packaged clips and rig');
    return { data, rig };
}

function verifySource(source, style, { data, rig }) {
    const directory = fs.mkdtempSync(path.join(os.tmpdir(), 'fightingarts-verify-assets-'));
    const generatedFile = animationFile(directory, style);
    const generatedStyleFiles = ['rig', 'timing'].map(kind => styleFile(directory, style, kind));
    try {
        execFileSync(process.execPath, [path.join(__dirname, 'export-santoryu.js'), source, path.dirname(generatedFile), style]);
        const generated = read(generatedFile);
        requireAsset(data.format_version === generated.format_version, 'animation format differs from export');
        const differences = [];
        const keys = new Set([...Object.keys(generated.animations), ...Object.keys(data.animations)]);
        for (const id of keys) {
            const expected = generated.animations[id];
            const actual = data.animations[id];
            if (isDeepStrictEqual(expected, actual)) continue;
            differences.push(expected && actual && expected.animation_length !== actual.animation_length
                ? id + ' duration (source ' + expected.animation_length + ', packaged ' + actual.animation_length + ')'
                : id + ' (missing or different keyframes)');
        }
        if (style === 'santoryu') {
            requireAsset(rig.cubes.length === read(source).elements.length, 'cube count mismatch');
        } else {
            for (const [index, kind] of ['rig', 'timing'].entries()) {
                if (!isDeepStrictEqual(read(generatedStyleFiles[index]), read(styleFile(assets, style, kind)))) differences.push(kind);
            }
        }
        requireAsset(!differences.length, 'export differences: ' + differences.join('; '));
        console.log('PASS ' + style + ': source export');
    } finally {
        for (const file of [generatedFile, ...generatedStyleFiles]) fs.rmSync(file, { force: true });
        for (const name of ['animations', 'styles']) {
            const folder = path.join(directory, name);
            if (fs.existsSync(folder)) fs.rmdirSync(folder);
        }
        fs.rmdirSync(directory);
    }
}

try {
    const [source = 'C:/Users/toins/OneDrive/Documentos/animações/santoryu_cespada.bbmodel', style = 'santoryu'] = process.argv.slice(2);
    if (source === '--packaged') {
        for (const id of styles) verifyPackaged(id);
    } else {
        requireAsset(styles.includes(style), 'usage: node tools/verify-assets.js [--packaged | FILE.bbmodel [santoryu|enxada|matter|kungfu|arco]]');
        verifySource(path.resolve(source), style, verifyPackaged(style));
    }
} catch (error) {
    console.error('Error: ' + error.message);
    process.exitCode = 1;
}
