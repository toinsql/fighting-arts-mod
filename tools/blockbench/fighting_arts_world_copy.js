(() => {
    'use strict';

    const menuId = 'fighting_arts';
    const label = 'Copiar peça com novo pai';
    const channels = ['position', 'rotation', 'scale'];
    const axes = ['x', 'y', 'z'];
    const epsilon = 1 / 1200;
    let action;

    function selectedPart() {
        return Group.first_selected || Outliner.selected[0];
    }

    function isSupported(node) {
        return node instanceof Group || node instanceof Cube || node instanceof Mesh;
    }

    function parentsOf(node) {
        const parents = [];
        for (let parent = node?.parent; parent instanceof Group; parent = parent.parent) parents.push(parent);
        return parents;
    }

    function subtree(node) {
        return [node, ...(node.children || []).flatMap(subtree)];
    }

    function sampleTimes(clip, dependencies, release, rate, singlePose) {
        if (singlePose) return [release];
        const start = release ?? 0;
        const end = Math.max(start, clip.length);
        const authored = new Set([start, end]);
        const discontinuities = [];
        for (const node of dependencies) {
            const animator = clip.animators[node.uuid];
            for (const channel of channels) {
                const keys = (animator?.[channel] || []).slice().sort((a, b) => a.time - b.time);
                keys.forEach((key, index) => {
                    if (key.time < start || key.time > end) return;
                    authored.add(key.time);
                    if (keys[index - 1]?.interpolation === 'step' || key.data_points.length > 1) {
                        const left = key.time - 2 * epsilon;
                        const right = key.time + 2 * epsilon;
                        if (left > start && left > (keys[index - 1]?.time ?? -Infinity) + epsilon) discontinuities.push(left);
                        if (key.data_points.length > 1 && right < end &&
                            right < (keys[index + 1]?.time ?? Infinity) - epsilon) discontinuities.push(right);
                    }
                });
            }
        }
        const keyTimes = [...authored].sort((a, b) => a - b);
        const times = new Set([...keyTimes, ...discontinuities]);
        let cursor = 0;
        for (let index = Math.ceil(start * rate); index / rate < end; index++) {
            const time = index / rate;
            while (keyTimes[cursor] < time - epsilon) cursor++;
            if (Math.abs(keyTimes[cursor] - time) > epsilon) times.add(time);
        }
        return [...times].sort((a, b) => a - b);
    }

    function relativeMatrix(parent, world, clip, time) {
        if (Math.abs(parent.determinant()) < 1e-18) {
            throw new Error(`O novo pai tem escala não invertível em “${clip.name}”, ${time.toFixed(3)} s.`);
        }
        return parent.clone().invert().multiply(world);
    }

    function capture(clip, source, target, nodes, times, hold) {
        // A wrapper at the old group's origin lets an individual cube keep its
        // original geometry and any animator in formats that animate elements.
        const sourceMesh = source instanceof Group ? source.mesh : source.mesh.parent;
        const targetMesh = target === 'root' ? Project.model_3d : target.mesh;
        const children = hold ? nodes.filter(node => node !== source || !(source instanceof Group))
            .filter(node => node.constructor.animator && node.mesh.fix_position && node.mesh.fix_rotation) : [];
        let heldWorld, heldChildren;
        return times.map(time => {
            Timeline.time = time;
            Animator.showDefaultPose(true);
            Animator.stackAnimations([clip], false);
            Animator.MolangParser.context.animation = clip;
            const weight = clip.blend_weight ? Math.max(0, Animator.MolangParser.parse(clip.blend_weight)) : 1;
            if (!Number.isFinite(weight)) throw new Error(`Peso inválido em “${clip.name}”.`);
            if (hold && !heldWorld) {
                heldWorld = sourceMesh.matrixWorld.clone();
                heldChildren = new Map(children.map(node => [node, node.mesh.matrix.clone()]));
            }
            return {time, weight, matrix: relativeMatrix(targetMesh.matrixWorld,
                heldWorld || sourceMesh.matrixWorld, clip, time), heldChildren};
        });
    }

    function cloneTree(node, parent, pairs, changes, name) {
        let copy;
        if (node instanceof Group) {
            copy = node.getChildlessCopy(false);
            Property.resetUniqueValues(Group, copy);
            if (name) copy.name = name;
            copy.sanitizeName();
            copy.createUniqueName();
            copy.addTo(parent).init();
            changes.groups.push(copy);
        } else {
            copy = new node.constructor(node);
            copy.addTo(parent).init();
            if (Condition(node.getTypeBehavior('unique_name'))) copy.createUniqueName();
            changes.elements.push(copy);
        }
        pairs.set(node, copy);
        for (const child of node.children || []) cloneTree(child, copy, pairs, changes);
        return copy;
    }

    function continuousEuler(quaternion, order, previous) {
        const euler = new THREE.Euler().setFromQuaternion(quaternion, order);
        const base = axes.map(axis => euler[axis]);
        if (!previous) return base;
        const alternate = base.slice();
        [...order.toLowerCase()].forEach((axis, index) => {
            const i = axes.indexOf(axis);
            alternate[i] = index === 1 ? Math.PI - alternate[i] : alternate[i] + Math.PI;
        });
        const unwrap = input => input.map((value, index) =>
            value + Math.round((previous[index] - value) / (2 * Math.PI)) * 2 * Math.PI);
        const distance = input => input.reduce((sum, value, index) => sum + (value - previous[index]) ** 2, 0);
        const first = unwrap(base), second = unwrap(alternate);
        return distance(first) <= distance(second) ? first : second;
    }

    function poseValues(clip, node, samples, getMatrix, selectedChannels = channels) {
        const mesh = node.mesh;
        const basePosition = mesh.fix_position;
        const baseRotation = mesh.fix_rotation;
        const position = new THREE.Vector3(), rotation = new THREE.Quaternion(), scale = new THREE.Vector3();
        const rebuilt = new THREE.Matrix4();
        let previous;
        return samples.map(sample => {
            const matrix = getMatrix(sample);
            matrix.decompose(position, rotation, scale);
            rebuilt.compose(position, rotation, scale);
            if (matrix.elements.some((value, index) => !Number.isFinite(value) ||
                !Number.isFinite(rebuilt.elements[index]) ||
                Math.abs(value - rebuilt.elements[index]) > 0.00005 * Math.max(1, Math.abs(value)))) {
                throw new Error(`Escala e rotação geram cisalhamento em “${clip.name}”, ${sample.time.toFixed(3)} s.`);
            }
            const euler = continuousEuler(rotation, baseRotation.order, previous);
            previous = euler;
            const delta = {
                position: axes.map(axis => position[axis] - basePosition[axis]),
                rotation: euler.map((value, index) => (value - baseRotation[axes[index]]) * 180 / Math.PI),
                scale: axes.map(axis => scale[axis] - 1),
            };
            if (!sample.weight && selectedChannels.some(channel => delta[channel].some(value => Math.abs(value) > 0.00001))) {
                throw new Error(`O peso de “${clip.name}” é zero em ${sample.time.toFixed(3)} s.`);
            }
            const weight = sample.weight || 1;
            for (const channel of channels) {
                delta[channel] = delta[channel].map(value => Number((value / weight +
                    (channel === 'scale' ? 1 : 0)).toFixed(8)));
            }
            return {time: sample.time, values: delta};
        });
    }

    function bakeTrack(clip, node, samples, getMatrix, original, keepPose = false) {
        const values = poseValues(clip, node, samples, getMatrix);
        const animator = clip.getBoneAnimator(node);
        if (!animator) throw new Error(`O formato não permite animar “${node.name}” neste clipe.`);
        let count = 0;
        for (const channel of channels) {
            if (!animator[channel]) continue;
            const required = new Set((original?.[channel] || []).map(key => key.time));
            const identity = channel === 'scale' ? 1 : 0;
            if ((channel === 'scale' || !keepPose) && !required.size &&
                values.every(frame => frame.values[channel].every(value => Math.abs(value - identity) <= 0.000001))) {
                continue;
            }
            for (const frame of compact(values, channel, required)) {
                const [x, y, z] = frame.values[channel];
                animator.addKeyframe({channel, time: frame.time, interpolation: 'linear', data_points: [{x, y, z}]});
                count++;
            }
        }
        return count;
    }

    function compact(frames, channel, required) {
        if (frames.length < 3) return frames;
        const keep = new Set([0, frames.length - 1]);
        frames.forEach((frame, index) => { if (required.has(frame.time)) keep.add(index); });
        const stops = [...keep].sort((a, b) => a - b);
        const ranges = stops.slice(1).map((end, index) => [stops[index], end]);
        while (ranges.length) {
            const [start, end] = ranges.pop();
            const first = frames[start], last = frames[end];
            let split = -1, largestError = 0.00001;
            for (let i = start + 1; i < end; i++) {
                const alpha = (frames[i].time - first.time) / (last.time - first.time);
                const error = Math.max(...frames[i].values[channel].map((value, axis) =>
                    Math.abs(value - first.values[channel][axis] * (1 - alpha) - last.values[channel][axis] * alpha)));
                if (error > largestError) {
                    split = i;
                    largestError = error;
                }
            }
            if (split !== -1) {
                keep.add(split);
                ranges.push([start, split], [split, end]);
            }
        }
        return frames.filter((frame, index) => keep.has(index));
    }

    function cloneAnimator(clip, node, original, extrasOnly) {
        if (!original?.keyframes.length) return 0;
        const keys = original.keyframes.filter(key => !extrasOnly || !channels.includes(key.channel));
        if (!keys.length) return 0;
        const animator = clip.getBoneAnimator(node);
        if (!animator) throw new Error(`O formato não permite animar “${node.name}” neste clipe.`);
        if (!extrasOnly) animator.extend(original.getUndoCopy({absolute_paths: true}));
        for (const key of keys) {
            const data = key.getUndoCopy(true);
            delete data.uuid;
            animator.addKeyframe(data);
        }
        return keys.length;
    }

    function captureExact(clip, source, target, inherit) {
        const own = clip.animators[source.uuid];
        // The visible sword can be a child with no keys of its own. Reuse the
        // closest animated attachment's schedule, but sample the selected piece.
        const original = own?.keyframes.some(key => channels.includes(key.channel)) ? own :
            (inherit ? parentsOf(source).map(node => clip.animators[node.uuid])
                .find(animator => animator?.keyframes.some(key => channels.includes(key.channel))) : undefined);
        const keys = original?.keyframes.filter(key => channels.includes(key.channel)) || [];
        if (!keys.length || (original === own && !(source instanceof Group))) return {clip, keys: []};
        const times = [...new Set(keys.map(key => key.time))].sort((a, b) => a - b);
        const samples = capture(clip, source, target, [], times, false);
        const extraPoints = new Map();
        const interpolate = original.interpolate;
        const hadOwnMethod = Object.prototype.hasOwnProperty.call(original, 'interpolate');
        try {
            for (const key of keys) {
                if (key.data_points.length < 2) continue;
                extraPoints.set(key, key.data_points.slice(1).map((point, index) => {
                    // Evaluate the other side of the discontinuity at the key time,
                    // keeping both parents at their pose at that same timestamp.
                    original.interpolate = function(channel, ...args) {
                        if (channel !== key.channel) return interpolate.call(this, channel, ...args);
                        return axes.map(axis => key.calc(axis, index + 1));
                    };
                    return capture(clip, source, target, [], [key.time], false)[0];
                }));
            }
        } finally {
            if (hadOwnMethod) original.interpolate = interpolate;
            else delete original.interpolate;
        }
        return {clip, original, keys, samples, extraPoints};
    }

    function anchorExactCopy(root, original, reference) {
        const position = new THREE.Vector3(), rotation = new THREE.Quaternion(), scale = new THREE.Vector3();
        reference.matrix.decompose(position, rotation, scale);
        const nodes = subtree(root);
        if (!original?.position?.length) {
            const shift = position.sub(root.mesh.fix_position).toArray();
            for (const node of nodes) {
                node.origin?.V3_add(shift);
                if (node instanceof Cube) {
                    node.from.V3_add(shift);
                    node.to.V3_add(shift);
                }
            }
        }
        if (!original?.rotation?.length) {
            root.rotation.V3_set(continuousEuler(rotation, root.mesh.fix_rotation.order)
                .map(value => value * 180 / Math.PI));
        }
        Canvas.updateAllBones(nodes.filter(node => node instanceof Group));
        Canvas.updateAllPositions();
    }

    function copyExactTrack(root, {clip, original, keys, samples, extraPoints}) {
        if (!keys.length) return 0;
        const values = new Map(poseValues(clip, root, samples, sample => sample.matrix,
            channels.filter(channel => original[channel]?.length)).map(frame => [frame.time, frame.values]));
        const animator = clip.getBoneAnimator(root);
        if (!animator) throw new Error(`O formato não permite animar “${root.name}” neste clipe.`);
        animator.extend(original.getUndoCopy({absolute_paths: true}));
        animator.rotation_global = false;
        for (const key of keys) {
            const data = key.getUndoCopy(true);
            delete data.uuid;
            const first = values.get(key.time)[key.channel];
            const points = [first];
            for (const sample of extraPoints.get(key) || []) {
                const value = poseValues(clip, root, [sample], frame => frame.matrix, [key.channel])[0].values[key.channel];
                points.push(key.channel === 'rotation' ? value.map((axis, index) =>
                    axis + 360 * Math.round((first[index] - axis) / 360)) : value);
            }
            data.data_points = data.data_points.map((point, index) => ({
                ...point, ...Object.fromEntries(axes.map((axis, i) => [axis, points[index][i]])),
            }));
            animator.addKeyframe(data);
        }
        return keys.length;
    }

    function copyWithParent(source, target, options) {
        const active = Animation.selected;
        const hold = options.mode === 'hold';
        const exact = options.mode === 'copy';
        const sameParent = source.parent === target;
        const clips = !hold && options.scope === 'all' ? Animation.all.slice() : [active];
        const nodes = subtree(source);
        if (nodes.some(node => node.ik_target || node.ik_source || node.bedrock_binding ||
            (node instanceof Mesh && node.getArmature()))) {
            throw new Error('O ramo contém vínculos de IK, armadura ou bindings. Escolha uma peça sem esses vínculos.');
        }
        if (target !== 'root' && nodes.includes(target)) throw new Error('Escolha um pai fora do ramo que será copiado.');
        const dependencies = new Set([source, ...parentsOf(source), ...(target === 'root' ? [] : [target, ...parentsOf(target)])]);
        const time = Timeline.time;
        const release = hold ? Math.max(0, Math.min(active.length, options.release)) : undefined;
        const rate = Math.max(1, Math.min(120, Math.round(options.rate) || active.snapping || 20));
        if (Timeline.playing) Timeline.pause();
        if (!exact && clips.reduce((sum, clip) => sum + Math.ceil(clip.length * rate), 0) > 24000 &&
            !(hold && target === 'root')) {
            throw new Error('Reduza a taxa de amostragem ou escolha apenas a animação selecionada.');
        }
        let plans, reference;
        try {
            if (exact) {
                plans = clips.map(clip => sameParent ? {clip} : captureExact(clip, source, target, options.inherit !== false));
                if (!sameParent) reference = capture(active, source, target, [], [Math.min(time, active.length)], false)[0];
            } else plans = clips.map(clip => {
                const times = sampleTimes(clip, dependencies, release, rate, hold && target === 'root');
                return {clip, samples: capture(clip, source, target, nodes, times, hold)};
            });
        } finally {
            Timeline.time = time;
            Animator.preview();
        }

        const changes = {groups: [], elements: [], outliner: true, animations: clips, selection: true};
        Undo.initEdit(changes);
        const pairs = new Map();
        let root, count = 0;
        try {
            const name = options.name.trim() || `${source.name}_copia`;
            if (source instanceof Group) {
                root = cloneTree(source, target, pairs, changes, name);
            } else {
                root = new Group({name, origin: source.parent instanceof Group ? source.parent.origin.slice() : [0, 0, 0]});
                root.createUniqueName();
                root.addTo(target).init();
                changes.groups.push(root);
                cloneTree(source, root, pairs, changes);
            }
            root.isOpen = true;
            Canvas.updateAllPositions();
            if (reference) anchorExactCopy(root, plans.find(plan => plan.clip === active)?.original, reference);
            for (const plan of plans) {
                const {clip, samples} = plan;
                if (exact && !sameParent) {
                    count += copyExactTrack(root, plan);
                } else if (!exact) {
                    count += bakeTrack(clip, root, samples, sample => sample.matrix,
                        !hold && source instanceof Group ? clip.animators[source.uuid] : null, hold);
                }
                for (const [original, copy] of pairs) {
                    const animator = clip.animators[original.uuid];
                    if (hold && copy !== root && samples[0].heldChildren.has(original)) {
                        count += bakeTrack(clip, copy, samples, sample => sample.heldChildren.get(original), null);
                        count += cloneAnimator(clip, copy, animator, true);
                    } else {
                        count += cloneAnimator(clip, copy, animator, copy === root && (!exact || !sameParent));
                    }
                }
            }
            root.select();
            active.getBoneAnimator(root)?.addToTimeline();
            Undo.finishEdit(label);
        } catch (error) {
            Undo.cancelEdit(true);
            throw error;
        } finally {
            Timeline.setTime(hold ? release : time);
            Animator.preview();
        }
        return count;
    }

    function openDialog() {
        const source = selectedPart();
        const clip = Animation.selected;
        if (!Format.bone_rig || Format.armature_rig || !Modes.animate || !clip || !isSupported(source)) {
            Blockbench.showQuickMessage('Em Animar, selecione um clipe e um grupo, cubo ou malha de um modelo com grupos animáveis.', 4800);
            return;
        }
        const project = Project;
        const branch = new Set(subtree(source));
        const options = {root: 'Sem pai (raiz do modelo)'};
        for (const group of Group.all) {
            if (branch.has(group)) continue;
            options[group.uuid] = [...parentsOf(group).reverse(), group].map(node => node.name).join(' / ');
        }
        new Dialog({id: 'fa_world_copy', title: label, width: 470, form: {
            name: {label: 'Nome da cópia', type: 'text', value: `${source.name}_copia`},
            parent: {label: 'Novo pai', type: 'select', value: 'root', options},
            mode: {label: 'Movimento', type: 'select', value: 'copy',
                options: {copy: 'Copiar somente os keyframes originais', hold: 'Usar a pose no momento da soltura',
                    sampled: 'Recriar trajetória por amostragem'}},
            scope: {label: 'Clipes', type: 'select', value: 'selected', condition: form => form.mode !== 'hold',
                options: {selected: 'Animação selecionada', all: 'Todas as animações'}},
            inherit: {label: 'Usar as chaves do grupo pai se a peça não tiver chaves próprias',
                type: 'checkbox', value: true, condition: form => form.mode === 'copy'},
            release: {label: 'Tempo da soltura (s)', type: 'number', value: Math.min(Timeline.time, clip.length),
                min: 0, max: clip.length, step: 1 / (clip.snapping || 20), condition: form => form.mode === 'hold'},
            rate: {label: 'Amostras por segundo', type: 'number', value: clip.snapping || 20, min: 1, max: 120,
                condition: form => form.mode === 'sampled' || (form.mode === 'hold' && form.parent !== 'root')},
        }, onConfirm(form) {
            try {
                if (Project !== project || Animation.selected !== clip || OutlinerNode.uuids[source.uuid] !== source) {
                    throw new Error('A seleção ou o projeto mudou. Abra o comando novamente.');
                }
                const target = form.parent === 'root' ? 'root' : OutlinerNode.uuids[form.parent];
                if (target !== 'root' && !(target instanceof Group)) throw new Error('O novo pai não está no modelo.');
                const count = copyWithParent(source, target, form);
                Blockbench.showQuickMessage(`Cópia criada · ${count} keyframes · Ctrl+Z para desfazer`, 4800);
            } catch (error) {
                Blockbench.showQuickMessage(error.message, 5500);
                console.error('[Fighting Arts World Copy]', error);
                return false;
            }
        }}).show();
    }

    Plugin.register('fighting_arts_world_copy', {
        title: 'Fighting Arts World Copy', author: 'Fighting Arts', icon: 'content_copy',
        description: 'Copia uma peça e suas animações para outro grupo, preservando a pose no espaço do modelo.',
        version: '1.1.1', min_version: '5.2.0', variant: 'both',
        onload() {
            action = new Action('fa_world_copy', {name: label, icon: 'content_copy', category: 'animation', click: openDialog});
            const existing = MenuBar.menus[menuId];
            const menu = existing || new BarMenu(menuId, [], {name: 'Fighting Arts'});
            menu.addAction(action);
            if (!existing) MenuBar.addMenu(menu, 'animation');
            MenuBar.update();
        },
        onunload() {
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
