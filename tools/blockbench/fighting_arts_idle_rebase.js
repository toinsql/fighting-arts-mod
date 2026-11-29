(() => {
    'use strict';

    const channels = {position: 'Posição', rotation: 'Rotação', scale: 'Escala'};
    const axes = ['x', 'y', 'z'];
    const storageKey = 'fighting_arts_idle_rebase.presets.v1';
    const editLabel = 'Fighting Arts · Aplicar movimento relativo';
    const menuId = 'fighting_arts';
    const sectionId = 'fighting_arts_idle_rebase';
    const actions = [], dialogs = new Set();

    const check = (label, value = true) => ({label, value, type: 'checkbox'});
    const select = (label, value, options) => ({label, value, options, type: 'select'});
    const number = (label, value, min, max, step) => ({label, value, min, max, step, type: 'number'});
    const selectedClip = () => Modes.animate && Animation.selected instanceof Animation
        && Animation.all.includes(Animation.selected);
    const normalize = value => value.trim().toLowerCase();
    const rounded = value => Number(value.toFixed(10));
    const neutral = channel => channel === 'scale' ? 1 : 0;

    function notify(message) {
        Blockbench.showQuickMessage(message, 5500);
    }

    function run(task) {
        try { return task(); }
        catch (error) {
            notify(error.message);
            console.error('[Fighting Arts Idle Rebase]', error);
            return false;
        }
    }

    function show(config) {
        const dialog = new Dialog({...config, onClose() {
            dialogs.delete(dialog);
            queueMicrotask(() => dialog.delete());
        }});
        dialogs.add(dialog);
        dialog.show();
    }

    function assertSelected(clip) {
        if (!selectedClip() || clip !== Animation.selected) {
            throw new Error('Abra o comando novamente com a animação de destino selecionada.');
        }
    }

    function ordered(track = []) {
        return track.slice().sort((a, b) => a.time - b.time);
    }

    function numericPoint(data, channel) {
        const values = axes.map(axis => {
            const value = data?.[axis];
            return value == null || String(value).trim() === '' ? neutral(channel) : Number(value);
        });
        return values.every(Number.isFinite) ? values : null;
    }

    function capture(clip, poseOnly) {
        const tracks = [];
        let expressions = 0;
        for (const group of Group.all) {
            const animator = clip.animators[group.uuid];
            if (!animator) continue;
            for (const channel of Object.keys(channels)) {
                const keys = ordered(animator[channel]);
                if (!keys.length) continue;
                const first = keys[0];
                const anchor = numericPoint(first.data_points[0], channel);
                if (!anchor) { expressions++; continue; }
                const track = {uuid: group.uuid, bone: group.name, channel, time: first.time, anchor};
                if (!poseOnly) {
                    const points = keys.map(key => key.data_points.map(data => numericPoint(data, channel)));
                    if (points.some(key => key.some(point => !point))) { expressions++; continue; }
                    track.keys = keys.map((key, index) => {
                        const {uuid, ...data} = key.getUndoCopy(true);
                        return {...data, offset: rounded(key.time - first.time),
                            data_points: points[index].map(point => point.map((value, axis) => rounded(value - anchor[axis])))};
                    });
                }
                tracks.push(track);
            }
        }
        return {tracks, expressions};
    }

    function readPresets() {
        const data = localStorage.getItem(storageKey);
        if (!data) return {motions: [], poses: []};
        let presets;
        try { presets = JSON.parse(data); }
        catch { throw new Error('O Blockbench não conseguiu ler a biblioteca de bases relativas.'); }
        if (!Array.isArray(presets?.motions) || !Array.isArray(presets?.poses)) {
            throw new Error('A biblioteca de bases relativas está em um formato desconhecido.');
        }
        return presets;
    }

    function savePreset(kind, name, captureResult, overwrite) {
        name = name.trim();
        if (!name || name.length > 80) throw new Error('Digite um nome de 1 a 80 caracteres.');
        if (!captureResult.tracks.length) throw new Error('O clipe precisa de faixas com keyframes numéricos para salvar a base.');
        const presets = readPresets();
        const list = presets[kind];
        const old = list.find(preset => normalize(preset.name) === normalize(name));
        if (old && !overwrite) throw new Error(`Já existe uma base chamada “${name}”. Marque a opção de substituição ou escolha outro nome.`);
        const saved = {id: old?.id || guid(), name, tracks: captureResult.tracks, expressions: captureResult.expressions};
        presets[kind] = [saved, ...list.filter(preset => preset !== old)];
        localStorage.setItem(storageKey, JSON.stringify(presets));
        return saved;
    }

    function saveDialog(poseOnly) {
        const clip = Animation.selected;
        const kind = poseOnly ? 'poses' : 'motions';
        show({id: `fair_save_${kind}`, title: poseOnly ? 'Salvar pose inicial' : 'Salvar movimento relativo', form: {
            name: {label: 'Nome na biblioteca', type: 'text', value: clip.name},
            overwrite: check('Substituir uma base de mesmo nome', false),
        }, onConfirm: form => run(() => {
            assertSelected(clip);
            const captured = capture(clip, poseOnly);
            const saved = savePreset(kind, form.name, captured, form.overwrite);
            notify(`“${saved.name}” salva com ${saved.tracks.length} faixas.${expressionNote(captured.expressions)}`);
        })});
    }

    function expressionNote(count) {
        return count ? ` Faixas preservadas por conter expressões MoLang: ${count}.` : '';
    }

    function createTrackIndex(tracks) {
        const groups = new Map(Group.all.map(group => [group.uuid, group]));
        const names = new Map();
        for (const group of groups.values()) {
            const name = normalize(group.name);
            if (!names.has(name)) names.set(name, []);
            names.get(name).push(group);
        }
        const matches = new Map(), ambiguous = new Set();
        let missing = 0;
        for (const track of tracks) {
            const byName = names.get(normalize(track.bone)) || [];
            const group = groups.get(track.uuid) || (byName.length === 1 ? byName[0] : null);
            if (!group) { missing++; continue; }
            const key = `${group.uuid}/${track.channel}`;
            if (matches.has(key)) ambiguous.add(key);
            matches.set(key, {group, track});
        }
        for (const key of ambiguous) matches.delete(key);
        return {matches, missing, ambiguous: ambiguous.size};
    }

    function buildKeys(track, anchor, start, config) {
        const strength = config.intensity / 100;
        const rate = config.timeScale / 100;
        const gains = track.anchor.map((value, axis) => {
            const relativeScale = track.channel === 'scale' && config.scaleMode === 'proportional' && value !== 0;
            return relativeScale ? strength * anchor[axis] / value : strength;
        });
        return track.keys.map(({offset, ...source}) => {
            const key = {...source, time: rounded(start + offset * rate),
                data_points: source.data_points.map(values => Object.fromEntries(axes.map((axis, index) => [axis,
                    String(rounded(anchor[index] + values[index] * gains[index]))])))};
            for (const side of ['left', 'right']) {
                const time = `bezier_${side}_time`, value = `bezier_${side}_value`;
                if (key[time]) key[time] = key[time].map(handle => rounded(handle * rate));
                if (key[value]) key[value] = key[value].map((handle, axis) => rounded(handle * gains[axis]));
            }
            return key;
        });
    }

    function applyMotion(dest, motion, pose, config) {
        assertSelected(dest);
        const source = createTrackIndex(motion.tracks);
        const savedPose = pose && createTrackIndex(pose.tracks).matches;
        const selectedGroups = config.groupScope === 'selected' ? new Set(config.groups) : null;
        const edits = [];
        let end = dest.length, noAnchor = 0, expressions = motion.expressions || 0;
        for (const [id, {group, track}] of source.matches) {
            const {channel} = track;
            if (!config[channel] || (selectedGroups && !selectedGroups.has(group.uuid))) continue;
            const first = ordered(dest.animators[group.uuid]?.[channel])[0];
            const reference = savedPose?.get(id)?.track;
            if ((savedPose && !reference) || (!savedPose && !first && !config.neutral)) { noAnchor++; continue; }
            const anchor = reference?.anchor || numericPoint(first?.data_points[0], channel);
            if (!anchor) { expressions++; continue; }
            const start = config.timeMode === 'source' ? track.time : first?.time ?? reference?.time ?? track.time;
            const keys = buildKeys(track, anchor, start, config);
            end = Math.max(end, keys.at(-1).time);
            edits.push({group, channel, keys});
        }
        if (!edits.length) throw new Error('Nenhuma faixa compatível. Confira os grupos, os canais e os primeiros keyframes da pose.');
        if (end > 10000) throw new Error('Os keyframes excedem a duração máxima do Blockbench.');
        if (end > dest.length + 1e-9 && !config.extend) throw new Error('O movimento ultrapassa o fim do clipe. Ative a extensão ou reduza a duração.');
        commit(dest, edits, end);
        const skipped = noAnchor + source.missing + source.ambiguous;
        notify(`Movimento aplicado em ${edits.length} faixas.${skipped ? ` Sem grupo ou pose correspondente: ${skipped}.` : ''}${expressionNote(expressions)}`);
        return edits.length;
    }

    function commit(clip, edits, end) {
        Undo.initEdit({animations: [clip], fightingArtsIdleRebase: true});
        const animators = new Set();
        try {
            for (const {group, channel, keys} of edits) {
                const animator = clip.getBoneAnimator(group);
                if (!animator?.[channel]) throw new Error(`Faixa indisponível neste clipe (${group.name} · ${channels[channel]}).`);
                for (const key of animator[channel].slice()) key.remove();
                for (const key of keys) animator.addKeyframe(key);
                animators.add(animator);
            }
            if (end > clip.length) clip.setLength(end);
        } catch (error) {
            Undo.cancelEdit(true);
            throw error;
        }
        for (const animator of animators) animator.addToTimeline(true);
        Undo.finishEdit(editLabel);
        Animator.preview();
    }

    function restoreLength({save}) {
        if (!save.aspects?.fightingArtsIdleRebase) return;
        for (const [uuid, data] of Object.entries(save.animations || {})) {
            const clip = Animation.all.find(animation => animation.uuid === uuid);
            // Blockbench restores the old duration while the replaced keyframes are still present.
            if (clip && clip.length !== data.length) clip.setLength(data.length);
        }
    }

    function applyDialog() {
        const dest = Animation.selected;
        const {motions, poses} = readPresets();
        const animations = [...Animation.all].sort((a, b) => a.name.localeCompare(b.name));
        const sources = Object.fromEntries([
            ...motions.map(motion => [`saved/${motion.id}`, `Movimento salvo · ${motion.name}`]),
            ...animations.map(clip => [`clip/${clip.uuid}`, `Clipe · ${clip.name}`]),
        ]);
        const references = Object.fromEntries([['current', 'Primeiros keyframes do destino'],
            ...poses.map(pose => [pose.id, `Pose salva · ${pose.name}`])]);
        const groups = Object.fromEntries(Group.all.map(group => [group.uuid, group.name]));
        const chosen = Group.all.filter(group => group.selected).map(group => group.uuid);
        const form = {
            source: select('Movimento de origem', Object.keys(sources)[0], sources),
            pose: select('Pose inicial', 'current', references),
            groupScope: select('Grupos', 'all', {all: 'Todos os grupos correspondentes', selected: 'Escolher grupos'}),
            groups: {label: 'Grupos a aplicar', type: 'multi_select', value: chosen, options: groups, condition: f => f.groupScope === 'selected'},
            ...Object.fromEntries(Object.entries(channels).map(([id, label]) => [id, check(label)])),
            intensity: number('Intensidade do movimento em %', 100, 0, 300, 1),
            timeMode: select('Posição na timeline', 'destination', {destination: 'A partir do primeiro keyframe de cada faixa do destino', source: 'A partir dos tempos da origem'}),
            timeScale: number('Duração dos intervalos em %', 100, 1, 500, 1),
            scaleMode: {...select('Transferência de escala', 'proportional', {proportional: 'Proporção da origem', difference: 'Diferença da origem'}), condition: f => f.scale},
            neutral: {...check('Usar valores neutros em faixas sem pose inicial', false), condition: f => f.pose === 'current'},
            extend: check('Estender o clipe quando necessário'),
        };
        show({id: 'fair_apply', title: `Aplicar movimento relativo · ${dest.name}`, width: 610, form,
            onConfirm: config => run(() => {
                assertSelected(dest);
                const [type, id] = config.source.split('/');
                const source = animations.find(clip => clip.uuid === id);
                const motion = type === 'saved' ? motions.find(motion => motion.id === id)
                    : source && Animation.all.includes(source) ? capture(source, false) : null;
                if (!motion) throw new Error('Selecione um movimento de origem disponível.');
                const pose = poses.find(pose => pose.id === config.pose);
                applyMotion(dest, motion, pose, config);
            })});
    }

    function addAction(id, name, icon, click, condition = selectedClip) {
        const action = new Action(id, {name, icon, condition, click: () => run(click)});
        actions.push(action);
    }

    function addMenuSection() {
        const existing = MenuBar.menus[menuId];
        const menu = existing || new BarMenu(menuId, [], {name: 'Fighting Arts'});
        menu.addAction({id: sectionId, name: 'Idle Rebase', icon: 'motion_photos_on',
            children: [...actions.slice(0, -1), '_', actions.at(-1)]});
        if (!existing) MenuBar.addMenu(menu, 'animation');
    }

    function removeMenuSection() {
        const menu = MenuBar.menus[menuId];
        if (!menu) return;
        if (Menu.open === menu) menu.hide();
        menu.removeAction(sectionId);
        if (!menu.structure.length) menu.delete();
        MenuBar.update();
    }

    function showHelp() {
        Blockbench.showMessageBox({title: 'Idle Rebase', icon: 'help_outline', message: [
            '1. Entre em **Animate**, selecione a idle original e use **Salvar movimento relativo**.',
            '2. Ajuste os primeiros keyframes do clipe de destino. Use **Salvar pose inicial** para guardar essa pose na biblioteca.',
            '3. Use **Aplicar movimento relativo** e escolha o movimento e a pose inicial.',
        ].join('\n')});
    }

    Plugin.register('fighting_arts_idle_rebase', {
        title: 'Fighting Arts Idle Rebase', author: 'Fighting Arts', icon: 'motion_photos_on',
        description: 'Reaplica o movimento de uma animação a partir de outra pose e salva bases para reutilizar.',
        version: '1.1.0', min_version: '5.2.0', variant: 'both',
        onload() {
            addAction('fair_save_motion', 'Salvar movimento relativo', 'save', () => saveDialog(false));
            addAction('fair_save_pose', 'Salvar pose inicial', 'bookmark_add', () => saveDialog(true));
            addAction('fair_apply_motion', 'Aplicar movimento relativo', 'motion_photos_on', applyDialog);
            addAction('fair_help', 'Como usar o Idle Rebase', 'help_outline', showHelp, () => true);
            addMenuSection();
            Blockbench.on('load_undo_save', restoreLength);
        },
        onunload() {
            removeMenuSection();
            Blockbench.removeListener('load_undo_save', restoreLength);
            for (const dialog of dialogs) dialog.hide().delete();
            dialogs.clear();
            for (const action of actions.splice(0)) action.delete();
        },
    });
})();
