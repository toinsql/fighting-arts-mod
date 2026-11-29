const fs = require('node:fs');
const path = require('node:path');

const source = process.argv[2];
if (!source) throw new Error('Use: node refresh-presets.cjs caminho/santoryu_cespada.bbmodel');
const model = JSON.parse(fs.readFileSync(source, 'utf8').replace(/^\uFEFF/, ''));
const groups = new Map(model.groups.map(group => [group.uuid, group.name]));
const body = {right_leg: ['rotation', 'position'], left_leg: ['rotation', 'position'],
    torso: ['position'], head: ['rotation', 'position']};
const arms = {right_arm: ['position', 'rotation', 'scale'], left_arm: ['position', 'rotation', 'scale']};
const locomotion = {...body, ...arms};
const hands = {...arms, right_item: arms.right_arm, left_item: arms.right_arm, left_item2: arms.right_arm};
const firstPerson = {...hands, body: ['position', 'rotation'], torso: ['position', 'rotation']};
const specs = {
    walk: locomotion, run: locomotion, walk_right: locomotion, walk_left: locomotion, walk_back: locomotion,
    idle_crouch: locomotion, idle_crouch2: locomotion, walk_crouch: locomotion,
    idle: arms, fall_ground: arms, fall_ground_walk_transition: arms,
    fp_idle: hands, fp_walk: hands, fp_run: hands, fp_jump: hands, fp_fall: hands, fp_fall_loop: hands,
};
for (const animation of model.animations) {
    if (animation.name.startsWith('fp_')) specs[animation.name] = firstPerson;
}
const entries = Object.entries(specs).map(([name, channels]) => {
    const animation = model.animations.find(clip => clip.name === name);
    if (!animation) throw new Error(`Clipe ausente: ${name}`);
    const bones = {};
    for (const [id, animator] of Object.entries(animation.animators)) {
        const bone = groups.get(id);
        if (!channels[bone]) continue;
        const keys = (animator.keyframes || []).filter(key => channels[bone].includes(key.channel));
        if (keys.length) bones[bone] = keys.map(({uuid, ...key}) => key).sort((a, b) => a.time - b.time);
    }
    const tracks = Object.entries(bones).map(([bone, keys]) => {
        const data = keys.map(key => `                ${JSON.stringify(key)},`).join('\n');
        return `            ${bone}: [\n${data}\n            ],`;
    });
    const property = /^[a-zA-Z_$][\w$]*$/.test(name) ? name : JSON.stringify(name);
    return `        ${property}: {length: ${animation.length}, loop: '${animation.loop}', bones: {\n${tracks.join('\n')}\n        }},`;
});
const target = path.join(__dirname, 'fighting_arts_animation.js');
const old = fs.readFileSync(target, 'utf8');
const next = old.replace(/(        \/\/ BEGIN PRESETS\r?\n)[\s\S]*?(        \/\/ END PRESETS)/, `$1${entries.join('\n')}\n$2`);
if (next !== old) fs.writeFileSync(target, next);
