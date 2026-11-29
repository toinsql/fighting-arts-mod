(() => {
    'use strict';

    const menuId = 'fighting_arts';
    const editLabel = 'Fighting Arts · Inverter animação';
    const axes = ['x', 'y', 'z'];
    const edge = 0.001;
    let action;

    const roundTime = time => Number(time.toFixed(10));
    const readPoint = point => point.getUndoCopy();
    const samePoint = (a, b) => axes.every(axis => a[axis] === b[axis]);

    function mirrorHandles(keyframe) {
        for (const property of ['time', 'value']) {
            const left = `bezier_left_${property}`, right = `bezier_right_${property}`;
            const sign = property === 'time' ? -1 : 1;
            const previousLeft = keyframe[left].slice();
            keyframe[left].splice(0, 3, ...keyframe[right].map(value => value * sign));
            keyframe[right].splice(0, 3, ...previousLeft.map(value => value * sign));
        }
    }

    function planTrack(animator, channel, length, wrap) {
        const originals = animator[channel].slice().sort((a, b) => a.time - b.time);
        const frames = originals.map(key => ({key, time: roundTime(length - key.time), interpolation: key.interpolation}));
        const support = [];
        if (!originals[0].transform || originals.length < 2) return {animator, channel, frames, support};

        for (const frame of frames) if (frame.interpolation === 'step') frame.interpolation = 'linear';
        const looping = animator.animation.loop === 'loop';
        const neighbour = index => originals[index] || (looping && originals.length >= 3
            ? originals[index < 0 ? originals.length - 2 : 1] : undefined);
        const wrappedTime = time => roundTime(time > length ? time - length : time);
        const intervals = originals.length - (wrap ? 0 : 1);
        for (let i = 0; i < intervals; i++) {
            const a = originals[i];
            if (a.interpolation !== 'step') continue;
            const j = (i + 1) % originals.length;
            const b = originals[j];
            const span = b.time - a.time + (j === 0 ? length : 0);
            if (span <= 0) continue;
            const held = readPoint(a.data_points.at(-1));
            const incoming = readPoint(b.data_points.at(-1));
            const before = neighbour(i - 1);
            const after = neighbour(j + 1);
            const joinsCatmull = before?.interpolation === 'catmullrom' || b.interpolation === 'catmullrom'
                || (b.interpolation !== 'step' && after?.interpolation === 'catmullrom');

            if (!joinsCatmull && b.interpolation !== 'bezier') {
                // In the reversed direction the authored value enters the key, then the old hold continues.
                frames[j].interpolation = 'step';
                frames[j].points = samePoint(incoming, held) ? [incoming] : [incoming, held];
                continue;
            }

            // An adjacent smooth segment may need both the original interpolation and a one-point Catmull neighbour.
            const offset = Math.min(edge, span / 4);
            const start = frames[j].time;
            support.push({channel, time: wrappedTime(start + offset), interpolation: 'step', data_points: [held]});
            if (before?.interpolation === 'catmullrom') {
                const tangent = readPoint(b.data_points[0]);
                support.push({channel, time: wrappedTime(start + span - offset), interpolation: 'linear',
                    data_points: samePoint(held, tangent) ? [held] : [held, tangent]});
            }
        }
        return {animator, channel, frames, support};
    }

    function restoreLength({save}) {
        if (!save.aspects?.fightingArtsReverse) return;
        for (const [uuid, snapshot] of Object.entries(save.animations || {})) {
            const clip = Animation.all.find(animation => animation.uuid === uuid);
            if (clip && clip.length !== snapshot.length) clip.setLength(snapshot.length);
        }
    }

    function reverseAnimation(clip) {
        const animators = Object.values(clip.animators);
        let length = clip.length;
        let count = 0;
        for (const animator of animators) for (const key of animator.keyframes) {
            length = Math.max(length, key.time);
            count++;
        }
        if (!count) throw new Error('A animação selecionada precisa de keyframes.');
        if (!Number.isFinite(length) || length > 10000) throw new Error('A animação excede a duração suportada pelo Blockbench.');

        const wrap = !!Format.animation_loop_wrapping && clip.loop === 'loop' && length > 0;
        const edits = animators.flatMap(animator => Object.keys(animator.channels)
            .filter(channel => animator[channel]?.length).map(channel => planTrack(animator, channel, length, wrap)));
        if (Timeline.playing) Timeline.pause();
        Undo.initEdit({animations: [clip], fightingArtsReverse: true});
        try {
            for (const {animator, channel, frames, support} of edits) {
                for (const {key, time, interpolation, points} of frames) {
                    key.time = time;
                    if (!key.transform) continue;
                    key.interpolation = interpolation;
                    if (points) key.extend({data_points: points});
                    else key.data_points.reverse();
                    mirrorHandles(key);
                }
                for (const key of support) animator.addKeyframe(key);
                animator[channel].sort((a, b) => a.time - b.time);
            }
            if (length > clip.length) clip.setLength(length);
        } catch (error) {
            Undo.cancelEdit(true);
            throw error;
        }
        Undo.finishEdit(editLabel);
        Timeline.setTime(0);
        updateKeyframeSelection();
        Animator.preview();
        return count;
    }

    function clickReverse() {
        try {
            const clip = Animation.selected;
            if (!Modes.animate || !(clip instanceof Animation)) {
                Blockbench.showQuickMessage('Entre em Animate e selecione a animação que deseja inverter.', 4500);
                return;
            }
            const count = reverseAnimation(clip);
            Blockbench.showQuickMessage(`“${clip.name}” invertida · ${count} keyframes. Ctrl+Z para desfazer.`, 4500);
        } catch (error) {
            Blockbench.showQuickMessage(error.message, 4500);
            console.error('[Fighting Arts Reverse Animation]', error);
        }
    }

    Plugin.register('fighting_arts_reverse_animation', {
        title: 'Fighting Arts Reverse Animation', author: 'Fighting Arts', icon: 'settings_backup_restore',
        description: 'Inverte os keyframes de uma animação inteira na timeline.',
        version: '1.0.0', min_version: '5.2.0', variant: 'both',
        onload() {
            action = new Action('faar_reverse', {name: 'Inverter animação', icon: 'settings_backup_restore',
                description: 'Inverte todos os keyframes da animação selecionada. Use Ctrl+Z para desfazer.',
                category: 'animation', click: clickReverse});
            const existing = MenuBar.menus[menuId];
            const menu = existing || new BarMenu(menuId, [], {name: 'Fighting Arts'});
            menu.addAction(action);
            if (!existing) MenuBar.addMenu(menu, 'animation');
            Blockbench.on('load_undo_save', restoreLength);
        },
        onunload() {
            Blockbench.removeListener('load_undo_save', restoreLength);
            const menu = MenuBar.menus[menuId];
            if (menu) {
                if (Menu.open === menu) menu.hide();
                menu.removeAction(action.id);
                if (!menu.structure.length) menu.delete();
                MenuBar.update();
            }
            action.delete();
            action = null;
        },
    });
})();
