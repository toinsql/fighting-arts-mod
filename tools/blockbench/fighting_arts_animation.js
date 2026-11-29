(() => {
    'use strict';

    const axes = ['x', 'y', 'z'];
    const channels = ['position', 'rotation', 'scale'];
    const copyAction = 'Fighting Arts · Copiar base';
    const adaptAction = 'Fighting Arts · Adaptar para primeira pessoa';
    const menuId = 'fighting_arts';
    const sectionId = 'fighting_arts_bases_and_preview';
    const bodyTracks = {
        right_leg: ['rotation', 'position'], left_leg: ['rotation', 'position'],
        torso: ['position'], head: ['rotation', 'position'],
        right_arm: ['rotation', 'position'], left_arm: ['rotation', 'position'],
    };
    const arms = ['right_arm', 'left_arm'];
    const items = ['right_item', 'left_item', 'left_item2'];
    const handsTracks = Object.fromEntries([...arms, ...items].map(name => [name, channels]));
    const variants = {
        fp_walk_right: 'walk_right', fp_walk_left: 'walk_left', fp_walk_back: 'walk_back',
        fp_idle_crouch: 'idle_crouch', fp_idle_crouch2: 'idle_crouch2', fp_walk_crouch: 'walk_crouch',
        fp_fall_ground: 'fall_ground', fp_fall_ground_walk_transition: 'fall_ground_walk_transition',
    };
    const bundled = {
        // BEGIN PRESETS
        walk: {length: 0.83333, loop: 'loop', bones: {
            torso: [
                {"channel":"position","data_points":[{"x":"0","y":"-1.25","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.25","z":"0"}],"time":0.08333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0.25","z":"0"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-1.25","z":"0"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.25","z":"0"}],"time":0.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0.25","z":"0"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-1.25","z":"0"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
            ],
            head: [
                {"channel":"rotation","data_points":[{"x":"1.25","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-2.5","y":"0","z":"0"}],"time":0.16667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.25","z":"0"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"2","y":"0","z":"0"}],"time":0.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0.1","z":"0"}],"time":0.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"1.25","y":"0","z":"0"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"0"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-2.5","y":"0","z":"0"}],"time":0.58333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.25","z":"0"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"2","y":"0","z":"0"}],"time":0.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0.1","z":"0"}],"time":0.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"1.25","y":"0","z":"0"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"0"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
            ],
            right_arm: [
                {"channel":"rotation","data_points":[{"x":"-23.8677","y":"-38.3473","z":"35.1874"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-22.014","y":"-39.322","z":"32.2317"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.75","z":"0.25"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-25.6306","y":"-37.3004","z":"38.0617"}],"time":0.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.25","z":"0.25"}],"time":0.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-23.8677","y":"-38.3473","z":"35.1874"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-22.014","y":"-39.322","z":"32.2317"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.75","z":"0.25"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-25.6306","y":"-37.3004","z":"38.0617"}],"time":0.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.25","z":"0.25"}],"time":0.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-23.8677","y":"-38.3473","z":"35.1874"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
            ],
            left_arm: [
                {"channel":"rotation","data_points":[{"x":"-23.8677","y":"38.3473","z":"-35.1874"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-22.014","y":"39.322","z":"-32.2317"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.75","z":"0.25"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-25.6306","y":"37.3004","z":"-38.0617"}],"time":0.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.25","z":"0.25"}],"time":0.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-23.8677","y":"38.3473","z":"-35.1874"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-22.014","y":"39.322","z":"-32.2317"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.75","z":"0.25"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-25.6306","y":"37.3004","z":"-38.0617"}],"time":0.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.25","z":"0.25"}],"time":0.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-23.8677","y":"38.3473","z":"-35.1874"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
            ],
            right_leg: [
                {"channel":"rotation","data_points":[{"x":"-22.6541","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.5"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-22.6541","y":"0","z":"0"}],"time":0.08333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0.45","z":"-1.44"}],"time":0.08333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"13.6","y":"0","z":"0"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0.75","z":"-1"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"9.8459","y":"0","z":"0"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"-2.25"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-6.01","y":"0","z":"0"}],"time":0.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-15.1541","y":"0","z":"0"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.75","z":"1.25"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-22.6541","y":"0","z":"0"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.5"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
            ],
            left_leg: [
                {"channel":"rotation","data_points":[{"x":"10.024","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"-2"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.55","z":"-0.55"}],"time":0.08333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-12.476","y":"0","z":"0"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.75"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-24.976","y":"0","z":"0"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-1","z":"1"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-24.976","y":"0","z":"0"}],"time":0.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0.38","z":"-1.25"}],"time":0.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"5.49","y":"0","z":"0"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0.75","z":"-0.25"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"18.57","y":"0","z":"0"}],"time":0.70833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"10.024","y":"0","z":"0"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"-2"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
            ],
        }},
        run: {length: 0.58333, loop: 'loop', bones: {
            torso: [
                {"channel":"position","data_points":[{"x":"0","y":"-2.5","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-1.5","z":"0"}],"time":0.04167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0"}],"time":0.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-2.5","z":"0"}],"time":0.29167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-1.5","z":"0"}],"time":0.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-2.5","z":"0"}],"time":0.58333,"color":-1,"interpolation":"catmullrom"},
            ],
            head: [
                {"channel":"rotation","data_points":[{"x":"11.25","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"12.84","y":"0","z":"0"}],"time":0.08333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.25","z":"0"}],"time":0.16667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"12.25","y":"0","z":"0"}],"time":0.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0.1","z":"0"}],"time":0.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"11.25","y":"0","z":"0"}],"time":0.29167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"0"}],"time":0.29167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"12.84","y":"0","z":"0"}],"time":0.375,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.25","z":"0"}],"time":0.45833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"12.25","y":"0","z":"0"}],"time":0.54167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0.1","z":"0"}],"time":0.54167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"11.25","y":"0","z":"0"}],"time":0.58333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"0"}],"time":0.58333,"color":-1,"interpolation":"catmullrom"},
            ],
            right_arm: [
                {"channel":"rotation","data_points":[{"x":"-61.7936","y":"-63.3788","z":"91.3591"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"1","y":"-0.5","z":"0.25"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"1","y":"-1","z":"0.25"}],"time":0.08333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-58.3547","y":"-61.0684","z":"81.8279"}],"time":0.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-66.2816","y":"-64.2536","z":"95.9898"}],"time":0.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"1","y":"-0.25","z":"0.25"}],"time":0.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-61.7936","y":"-63.3788","z":"91.3591"}],"time":0.29167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"1","y":"-0.5","z":"0.25"}],"time":0.29167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"1","y":"-1","z":"0.25"}],"time":0.375,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-58.3547","y":"-61.0684","z":"81.8279"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-66.2816","y":"-64.2536","z":"95.9898"}],"time":0.54167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"1","y":"-0.25","z":"0.25"}],"time":0.54167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-61.7936","y":"-63.3788","z":"91.3591"}],"time":0.58333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"1","y":"-0.5","z":"0.25"}],"time":0.58333,"color":-1,"interpolation":"catmullrom"},
            ],
            left_arm: [
                {"channel":"rotation","data_points":[{"x":"-61.7936","y":"63.3788","z":"-91.3591"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-1","y":"-0.5","z":"0.25"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-1","y":"-1","z":"0.25"}],"time":0.08333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-58.3547","y":"61.0684","z":"-81.8279"}],"time":0.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-66.2816","y":"64.2536","z":"-95.9898"}],"time":0.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-1","y":"-0.25","z":"0.25"}],"time":0.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-61.7936","y":"63.3788","z":"-91.3591"}],"time":0.29167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-1","y":"-0.5","z":"0.25"}],"time":0.29167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-1","y":"-1","z":"0.25"}],"time":0.375,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-58.3547","y":"61.0684","z":"-81.8279"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-66.2816","y":"64.2536","z":"-95.9898"}],"time":0.54167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-1","y":"-0.25","z":"0.25"}],"time":0.54167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-61.7936","y":"63.3788","z":"-91.3591"}],"time":0.58333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-1","y":"-0.5","z":"0.25"}],"time":0.58333,"color":-1,"interpolation":"catmullrom"},
            ],
            right_leg: [
                {"channel":"rotation","data_points":[{"x":"-62.6039","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-3.5","z":"1.75"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-62.6039","y":"0","z":"0"}],"time":0.04167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-34.48","y":"0","z":"0"}],"time":0.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"1.38","z":"-2.92"}],"time":0.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"33.997","y":"0","z":"0"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.26","z":"-2.36"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"29.8961","y":"0","z":"0"}],"time":0.29167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-1.5","z":"-2.5"}],"time":0.29167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-7.24","y":"0","z":"0"}],"time":0.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.7","z":"-1.87"}],"time":0.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-40.1039","y":"0","z":"0"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-1.25","z":"0.75"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-46.06","y":"0","z":"0"}],"time":0.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-2.75","z":"1.96"}],"time":0.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-62.6039","y":"0","z":"0"}],"time":0.58333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-3.5","z":"1.75"}],"time":0.58333,"color":-1,"interpolation":"catmullrom"},
            ],
            left_leg: [
                {"channel":"rotation","data_points":[{"x":"32.4161","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-2","z":"-2.25"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-1.01","z":"-0.86"}],"time":0.04167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-45.0839","y":"0","z":"0"}],"time":0.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-2","z":"3"}],"time":0.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-57.43","y":"0","z":"0"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-57.5839","y":"0","z":"0"}],"time":0.29167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-3","z":"2.75"}],"time":0.29167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-40.0839","y":"0","z":"0"}],"time":0.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.31","z":"-2.09"}],"time":0.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-16.02","y":"0","z":"0"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"2.14","z":"-2.47"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"37.202","y":"0","z":"0"}],"time":0.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-1.78","z":"-2.24"}],"time":0.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"32.4161","y":"0","z":"0"}],"time":0.58333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-2","z":"-2.25"}],"time":0.58333,"color":-1,"interpolation":"catmullrom"},
            ],
        }},
        walk_right: {length: 0.83333, loop: 'loop', bones: {
            torso: [
                {"channel":"position","data_points":[{"x":"0","y":"-1.25","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-1.25","z":"0"}],"time":0.08333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.75","z":"0"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-1.25","z":"0"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-1.25","z":"0"}],"time":0.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.75","z":"0"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-1.25","z":"0"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
            ],
            head: [
                {"channel":"rotation","data_points":[{"x":"1.25","y":"0.05","z":"2.5"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-2.4976","y":"-0.109","z":"2.5"}],"time":0.16667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.25","z":"0"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"1.9981","y":"0.0872","z":"2.5"}],"time":0.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0.1","z":"0"}],"time":0.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"1.2488","y":"0.0545","z":"2.5"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"0"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-2.4976","y":"-0.109","z":"2.5"}],"time":0.58333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.25","z":"0"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"1.9981","y":"0.0872","z":"2.5"}],"time":0.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0.1","z":"0"}],"time":0.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"1.2488","y":"0.0545","z":"2.5"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"0"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
            ],
            right_arm: [
                {"channel":"rotation","data_points":[{"x":"-25.8029","y":"-41.944","z":"26.5699"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-18.7523","y":"-42.4078","z":"19.6382"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.75","z":"0.25"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-23.3941","y":"-42.2503","z":"26.7236"}],"time":0.29167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.25","z":"0.25"}],"time":0.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-25.8029","y":"-41.944","z":"26.5699"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-18.7523","y":"-42.4078","z":"19.6382"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.75","z":"0.25"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-23.3941","y":"-42.2503","z":"26.7236"}],"time":0.70833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.25","z":"0.25"}],"time":0.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-25.8029","y":"-41.944","z":"26.5699"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
            ],
            left_arm: [
                {"channel":"rotation","data_points":[{"x":"-20.3686","y":"33.7725","z":"-46.2005"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-20.8389","y":"34.948","z":"-46.8831"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.75","z":"0.25"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-19.9037","y":"33.9261","z":"-49.6497"}],"time":0.29167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.25","z":"0.25"}],"time":0.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-20.3686","y":"33.7725","z":"-46.2005"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-20.8389","y":"34.948","z":"-46.8831"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.75","z":"0.25"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-19.9037","y":"33.9261","z":"-49.6497"}],"time":0.70833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.25","z":"0.25"}],"time":0.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-20.3686","y":"33.7725","z":"-46.2005"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
            ],
            right_leg: [
                {"channel":"rotation","data_points":[{"x":"-12.649","y":"0.0399","z":"15"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.5","y":"-0.5","z":"1.5"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-10.763","y":"-5.5105","z":"-12.0108"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.5","y":"-0.5","z":"1.5"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-10.4395","y":"-7.1825","z":"-19.3385"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-0.5","y":"-0.5","z":"1.5"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-10.4395","y":"-7.1825","z":"-19.3385"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.94","y":"0.5","z":"1.5"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-12.649","y":"0.0399","z":"15"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.5","y":"-0.5\n","z":"1.5"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
            ],
            left_leg: [
                {"channel":"rotation","data_points":[{"x":"7.5232","y":"0.006","z":"-15"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-1.25","y":"-0.25","z":"-1.5"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"7.4954","y":"-0.6478","z":"-10.0428"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.25","y":"0.5","z":"-1.5"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"6.1777","y":"-4.3018","z":"19.7675"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.25","y":"-0.75","z":"-1.5"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"7.4697","y":"-1.8181","z":"-1.0629"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.25","y":"-0.75","z":"-1.5"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"7.5232","y":"0.006","z":"-15"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-1.25","y":"-0.25","z":"-1.5"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
            ],
        }},
        walk_left: {length: 0.83333, loop: 'loop', bones: {
            torso: [
                {"channel":"position","data_points":[{"x":"0","y":"-1.25","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-1.25","z":"0"}],"time":0.08333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.75","z":"0"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-1.25","z":"0"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-1.25","z":"0"}],"time":0.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.75","z":"0"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-1.25","z":"0"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
            ],
            head: [
                {"channel":"rotation","data_points":[{"x":"1.2409","y":"0.1588","z":"-2.5"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-2.4976","y":"-0.109","z":"-2.5"}],"time":0.16667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.25","z":"0"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"1.9981","y":"0.0872","z":"-2.5"}],"time":0.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0.1","z":"0"}],"time":0.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"1.2488","y":"0.0545","z":"-2.5"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"0"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-2.4976","y":"-0.109","z":"-2.5"}],"time":0.58333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.25","z":"0"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"1.9981","y":"0.0872","z":"-2.5"}],"time":0.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0.1","z":"0"}],"time":0.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"1.2488","y":"0.0545","z":"-2.5"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"0"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
            ],
            right_arm: [
                {"channel":"rotation","data_points":[{"x":"-17.7748","y":"-30.9602","z":"47.8362"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.25","y":"-0.5","z":"0.25"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-20.4307","y":"-24.6599","z":"49.7338"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.25","y":"-1","z":"0.25"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-24.4255","y":"-28.799","z":"50.9447"}],"time":0.29167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.25","y":"-0.4","z":"0.25"}],"time":0.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-17.7748","y":"-30.9602","z":"47.8362"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.25","y":"-0.5","z":"0.25"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-20.4307","y":"-24.6599","z":"49.7338"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.25","y":"-1","z":"0.25"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-24.4255","y":"-28.799","z":"50.9447"}],"time":0.70833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.25","y":"-0.4","z":"0.25"}],"time":0.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-17.7748","y":"-30.9602","z":"47.8362"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.25","y":"-0.5","z":"0.25"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
            ],
            left_arm: [
                {"channel":"rotation","data_points":[{"x":"-16.4865","y":"30.9695","z":"-14.4098"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-0.5","y":"-0.5","z":"0.25"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-17.5169","y":"27.3755","z":"-13.1133"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-0.5","y":"-1","z":"0.25"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-17.8933","y":"29.8249","z":"-12.0963"}],"time":0.29167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-0.5","y":"-0.4","z":"0.25"}],"time":0.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-16.4865","y":"30.9695","z":"-14.4098"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-0.5","y":"-0.5","z":"0.25"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-17.5169","y":"27.3755","z":"-13.1133"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-0.5","y":"-1","z":"0.25"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-17.8933","y":"29.8249","z":"-12.0963"}],"time":0.70833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-0.5","y":"-0.4","z":"0.25"}],"time":0.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-16.4865","y":"30.9695","z":"-14.4098"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-0.5","y":"-0.5","z":"0.25"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
            ],
            right_leg: [
                {"channel":"rotation","data_points":[{"x":"12.649","y":"-0.0399","z":"15"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.5","y":"-1.25","z":"-1.5"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"10.4395","y":"7.1825","z":"-19.3385"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.94","y":"0.5","z":"-1.5"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"7.9395","y":"7.1825","z":"-19.3385"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-0.5","y":"-1.25","z":"-1.5"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"12.7122","y":"3.2828","z":"5.468"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.5","y":"-1.25","z":"-1.5"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"12.649","y":"0.0399","z":"15"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.5","y":"-1.25\n","z":"-1.5"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
            ],
            left_leg: [
                {"channel":"rotation","data_points":[{"x":"-12.5232","y":"-0.006","z":"-15"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-1.25","y":"-1.25","z":"1.5"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-6.7503","y":"3.6853","z":"13.8383"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.25","y":"-1.25","z":"1.5"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-6.1777","y":"4.3018","z":"19.7675"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.25","y":"-1.25","z":"1.5"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-7.4954","y":"0.6478","z":"-10.0428"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.25","y":"0.5","z":"1.5"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-12.5232","y":"-0.006","z":"-15"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-1.25","y":"-1.25","z":"1.5"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
            ],
        }},
        walk_back: {length: 0.83333, loop: 'loop', bones: {
            torso: [
                {"channel":"position","data_points":[{"x":"0","y":"-1.25","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.25","z":"0"}],"time":0.08333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0.25","z":"0"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-1.25","z":"0"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-.25","z":"0"}],"time":0.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0.25","z":"0"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-1.25","z":"0"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
            ],
            head: [
                {"channel":"rotation","data_points":[{"x":"-8.75","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-13","y":"0","z":"0"}],"time":0.16667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.25","z":"0"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-8","y":"0","z":"0"}],"time":0.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0.1","z":"0"}],"time":0.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-8.75","y":"0","z":"0"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"0"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-13","y":"0","z":"0"}],"time":0.58333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.25","z":"0"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-8","y":"0","z":"0"}],"time":0.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0.1","z":"0"}],"time":0.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-8.75","y":"0","z":"0"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"0"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
            ],
            right_arm: [
                {"channel":"rotation","data_points":[{"x":"-2.9021","y":"-40.0881","z":"25.7659"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-1.014","y":"-41.322","z":"22.2317"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.75","z":"0.25"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-4.6306","y":"-39.3004","z":"28.0617"}],"time":0.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.25","z":"0.25"}],"time":0.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-2.9021","y":"-40.0881","z":"25.7659"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-1.014","y":"-41.322","z":"22.2317"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.75","z":"0.25"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-4.6306","y":"-39.3004","z":"28.0617"}],"time":0.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.25","z":"0.25"}],"time":0.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-2.9021","y":"-40.0881","z":"25.7659"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
            ],
            left_arm: [
                {"channel":"rotation","data_points":[{"x":"-2.9021","y":"40.0881","z":"-25.7659"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-1.014","y":"42.322","z":"-22.2317"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.75","z":"0.25"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-4.6306","y":"39.3004","z":"-28.0617"}],"time":0.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.25","z":"0.25"}],"time":0.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-2.9021","y":"40.0881","z":"-25.7659"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-1.014","y":"42.322","z":"-22.2317"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.75","z":"0.25"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-4.6306","y":"39.3004","z":"-28.0617"}],"time":0.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.25","z":"0.25"}],"time":0.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-2.9021","y":"40.0881","z":"-25.7659"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
            ],
            right_leg: [
                {"channel":"rotation","data_points":[{"x":"22.6541","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"-0.5"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-22.6541","y":"0","z":"0"}],"time":0.08333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0.45","z":"-1.44"}],"time":0.08333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-22.6541","y":"0","z":"0"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0.75","z":"-1"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-9.8459","y":"0","z":"0"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.5"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"6.01","y":"0","z":"0"}],"time":0.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"15.1541","y":"0","z":"0"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.75","z":"-1.25"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"22.6541","y":"0","z":"0"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"-0.5"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
            ],
            left_leg: [
                {"channel":"rotation","data_points":[{"x":"-10.024","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"1"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.55","z":"0.55"}],"time":0.08333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"12.476","y":"0","z":"0"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"-0.75"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"24.976","y":"0","z":"0"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-1","z":"-1"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-24.976","y":"0","z":"0"}],"time":0.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0.38","z":"-1.25"}],"time":0.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-24.976","y":"0","z":"0"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0.75","z":"-1"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-18.57","y":"0","z":"0"}],"time":0.70833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-10.024","y":"0","z":"0"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"1"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
            ],
        }},
        idle_crouch: {length: 4, loop: 'loop', bones: {
            torso: [
                {"channel":"position","data_points":[{"x":"0","y":"-5","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-4.5","z":"0"}],"time":2,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-5","z":"0"}],"time":4,"color":-1,"interpolation":"catmullrom"},
            ],
            head: [
                {"channel":"rotation","data_points":[{"x":"8.75","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"10","y":"-2.6582","z":"2.3312"}],"time":1.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"12.5","y":"0","z":"0"}],"time":2,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"10.25","y":"2.9787","z":"-2.6942"}],"time":3.29167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"8.75","y":"0","z":"0"}],"time":4,"color":-1,"interpolation":"catmullrom"},
            ],
            right_arm: [
                {"channel":"rotation","data_points":[{"x":"24.2036","y":"-38.0336","z":"6.752"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"0.25"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"27.1247","y":"-29.7866","z":"0.518"}],"time":1.16667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":2,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"24.0716","y":"-38.2199","z":"6.1959"}],"time":2.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"0.25"}],"time":3,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"26.3111","y":"-32.8414","z":"7.5874"}],"time":3.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"24.2036","y":"-38.0336","z":"6.752"}],"time":4,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":4,"color":-1,"interpolation":"catmullrom"},
            ],
            left_arm: [
                {"channel":"rotation","data_points":[{"x":"24.2036","y":"38.0336","z":"-6.752"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"29.0766","y":"25.3601","z":"4.5932"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"0.25"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":2,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"24.0716","y":"38.2199","z":"-6.1959"}],"time":2.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"0.25"}],"time":3,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"32.3252","y":"33.7377","z":"-1.5614"}],"time":3.16667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"24.2036","y":"38.0336","z":"-6.752"}],"time":4,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":4,"color":-1,"interpolation":"catmullrom"},
            ],
            right_leg: [
                {"channel":"rotation","data_points":[{"x":"-53.7385","y":"-8.0317","z":"1.567"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.25","y":"-3.75","z":"-2"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-48.7385","y":"-8.0317","z":"1.567"}],"time":2,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.25","y":"-3.25","z":"-2"}],"time":2,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-53.7385","y":"-8.0317","z":"1.567"}],"time":4,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.25","y":"-3.75","z":"-2"}],"time":4,"color":-1,"interpolation":"catmullrom"},
            ],
            left_leg: [
                {"channel":"rotation","data_points":[{"x":"-7.56","y":"10.02","z":"-0.33"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-0.25","y":"-0.5","z":"-4"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-5.06","y":"10.02","z":"-0.33"}],"time":2,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-0.25","y":"-0.25","z":"-4"}],"time":2,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-7.56","y":"10.02","z":"-0.33"}],"time":4,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-0.25","y":"-0.5","z":"-4"}],"time":4,"color":-1,"interpolation":"catmullrom"},
            ],
        }},
        idle_crouch2: {length: 4, loop: 'loop', bones: {
            torso: [
                {"channel":"position","data_points":[{"x":"0","y":"-5","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-4.5","z":"0"}],"time":2,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-5","z":"0"}],"time":4,"color":-1,"interpolation":"catmullrom"},
            ],
            head: [
                {"channel":"rotation","data_points":[{"x":"8.75","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"10","y":"-2.6582","z":"2.3312"}],"time":1.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"12.5","y":"0","z":"0"}],"time":2,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"10.25","y":"2.9787","z":"-2.6942"}],"time":3.29167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"8.75","y":"0","z":"0"}],"time":4,"color":-1,"interpolation":"catmullrom"},
            ],
            right_arm: [
                {"channel":"rotation","data_points":[{"x":"24.2036","y":"-38.0336","z":"6.752"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"0.25"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"27.1247","y":"-29.7866","z":"0.518"}],"time":1.16667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":2,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"24.0716","y":"-38.2199","z":"6.1959"}],"time":2.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"0.25"}],"time":3,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"26.3111","y":"-32.8414","z":"7.5874"}],"time":3.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"24.2036","y":"-38.0336","z":"6.752"}],"time":4,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":4,"color":-1,"interpolation":"catmullrom"},
            ],
            left_arm: [
                {"channel":"rotation","data_points":[{"x":"24.2036","y":"38.0336","z":"-6.752"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"29.0766","y":"25.3601","z":"4.5932"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"0.25"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":2,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"24.0716","y":"38.2199","z":"-6.1959"}],"time":2.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"0.25"}],"time":3,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"32.3252","y":"33.7377","z":"-1.5614"}],"time":3.16667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"24.2036","y":"38.0336","z":"-6.752"}],"time":4,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":4,"color":-1,"interpolation":"catmullrom"},
            ],
            right_leg: [
                {"channel":"rotation","data_points":[{"x":"-7.56","y":"-10.02","z":"0.33"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.25","y":"-0.5","z":"-4"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-5.06","y":"-10.02","z":"0.33"}],"time":2,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.25","y":"-0.25","z":"-4"}],"time":2,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-7.56","y":"-10.02","z":"0.33"}],"time":4,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.25","y":"-0.5","z":"-4"}],"time":4,"color":-1,"interpolation":"catmullrom"},
            ],
            left_leg: [
                {"channel":"rotation","data_points":[{"x":"-53.7385","y":"8.0317","z":"-1.567"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-0.25","y":"-3.75","z":"-2"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-48.7385","y":"8.0317","z":"-1.567"}],"time":2,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-0.25","y":"-3.25","z":"-2"}],"time":2,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-53.7385","y":"8.0317","z":"-1.567"}],"time":4,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-0.25","y":"-3.75","z":"-2"}],"time":4,"color":-1,"interpolation":"catmullrom"},
            ],
        }},
        walk_crouch: {length: 1, loop: 'loop', bones: {
            torso: [
                {"channel":"position","data_points":[{"x":"0","y":"-4.25","z":"0.25"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-3.25","z":"0.25"}],"time":0.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-2.75","z":"0.25"}],"time":0.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-4.25","z":"0.25"}],"time":0.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-3.25","z":"0.25"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-2.75","z":"0.25"}],"time":0.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-4.25","z":"0.25"}],"time":1,"color":-1,"interpolation":"catmullrom"},
            ],
            head: [
                {"channel":"rotation","data_points":[{"x":"11.25","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"8.75","y":"0","z":"0"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.25","z":"0"}],"time":0.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"13.25","y":"0","z":"0"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0.1","z":"0"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"11.25","y":"0","z":"0"}],"time":0.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"0"}],"time":0.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"8.75","y":"0","z":"0"}],"time":0.70833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.25","z":"0"}],"time":0.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"13.25","y":"0","z":"0"}],"time":0.91667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0.1","z":"0"}],"time":0.91667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"11.25","y":"0","z":"0"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"0"}],"time":1,"color":-1,"interpolation":"catmullrom"},
            ],
            right_arm: [
                {"channel":"rotation","data_points":[{"x":"-23.8677","y":"-38.3473","z":"35.1874"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-22.014","y":"-39.322","z":"32.2317"}],"time":0.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.75","z":"0.25"}],"time":0.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-25.6306","y":"-37.3004","z":"38.0617"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.25","z":"0.25"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-23.8677","y":"-38.3473","z":"35.1874"}],"time":0.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":0.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-22.014","y":"-39.322","z":"32.2317"}],"time":0.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.75","z":"0.25"}],"time":0.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-25.6306","y":"-37.3004","z":"38.0617"}],"time":0.91667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.25","z":"0.25"}],"time":0.91667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-23.8677","y":"-38.3473","z":"35.1874"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":1,"color":-1,"interpolation":"catmullrom"},
            ],
            left_arm: [
                {"channel":"rotation","data_points":[{"x":"-23.8677","y":"38.3473","z":"-35.1874"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-22.014","y":"39.322","z":"-32.2317"}],"time":0.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.75","z":"0.25"}],"time":0.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-25.6306","y":"37.3004","z":"-38.0617"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.25","z":"0.25"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-23.8677","y":"38.3473","z":"-35.1874"}],"time":0.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":0.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-22.014","y":"39.322","z":"-32.2317"}],"time":0.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.75","z":"0.25"}],"time":0.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-25.6306","y":"37.3004","z":"-38.0617"}],"time":0.91667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.25","z":"0.25"}],"time":0.91667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-23.8677","y":"38.3473","z":"-35.1874"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":1,"color":-1,"interpolation":"catmullrom"},
            ],
            right_leg: [
                {"channel":"rotation","data_points":[{"x":"-57.6541","y":"-8","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.25","y":"-5","z":"-1.25"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-57.6541","y":"-8","z":"0"}],"time":0.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.25","y":"-2.55","z":"-4.19"}],"time":0.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"13.6","y":"-8","z":"0"}],"time":0.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.25","y":"-0.5","z":"-2.75"}],"time":0.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"9.8459","y":"-8","z":"0"}],"time":0.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.25","y":"-0.25","z":"-2.25"}],"time":0.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-31.01","y":"-8","z":"0"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.25","y":"-2.55","z":"-3.42"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-42.6541","y":"-8","z":"0"}],"time":0.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.25","y":"-3.75","z":"-2"}],"time":0.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-57.6541","y":"-8","z":"0"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.25","y":"-5","z":"-1.25"}],"time":1,"color":-1,"interpolation":"catmullrom"},
            ],
            left_leg: [
                {"channel":"rotation","data_points":[{"x":"5.024","y":"10","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-0.25","y":"-0.25","z":"-2.75"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-33.79","y":"10","z":"0"}],"time":0.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-0.25","y":"-2.55","z":"-2.3"}],"time":0.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-42.476","y":"10","z":"0"}],"time":0.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-0.25","y":"-3.75","z":"-1.5"}],"time":0.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-57.976","y":"10","z":"0"}],"time":0.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-0.25","y":"-5","z":"-1.25"}],"time":0.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-62.976","y":"10","z":"0"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-0.25","y":"-3.37","z":"-2.5"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"5.49","y":"10","z":"0"}],"time":0.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-0.25","y":"0.75","z":"-2.75"}],"time":0.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"18.57","y":"10","z":"0"}],"time":0.875,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"5.024","y":"10","z":"0"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-0.25","y":"-0.25","z":"-2.75"}],"time":1,"color":-1,"interpolation":"catmullrom"},
            ],
        }},
        idle: {length: 4, loop: 'loop', bones: {
            right_arm: [
                {"channel":"rotation","data_points":[{"x":"-15.0716","y":"-40.2199","z":"29.1959"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"0.25"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-12.1247","y":"-31.7866","z":"23.518"}],"time":1.16667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":2,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-15.0716","y":"-40.2199","z":"29.1959"}],"time":2.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"0.25"}],"time":3,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-13.3111","y":"-34.8414","z":"30.5874"}],"time":3.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-15.0716","y":"-40.2199","z":"29.1959"}],"time":4,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":4,"color":-1,"interpolation":"catmullrom"},
            ],
            left_arm: [
                {"channel":"rotation","data_points":[{"x":"-15.0716","y":"40.2199","z":"-29.1959"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-10.0766","y":"27.3601","z":"-19.5932"}],"time":0.83333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"0.25"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":2,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-15.0716","y":"40.2199","z":"-29.1959"}],"time":2.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"0.25"}],"time":3,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-7.3252","y":"35.7377","z":"-24.5614"}],"time":3.16667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-15.0716","y":"40.2199","z":"-29.1959"}],"time":4,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":4,"color":-1,"interpolation":"catmullrom"},
            ],
        }},
        fall_ground: {length: 1.5, loop: 'hold', bones: {
            right_arm: [
                {"channel":"rotation","data_points":[{"x":"-2.2646","y":"-3.2171","z":"47.9915"}],"time":0,"color":-1,"interpolation":"bezier","bezier_linked":true,"bezier_left_time":[0,-0.011,-0.026],"bezier_left_value":[27.38858,-8.74299,5.65723],"bezier_right_time":[0,0.011,0.026],"bezier_right_value":[-27.38858,8.74299,-5.65723]},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"40.5777","y":"10","z":"24.3194"}],"time":0.08333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-2.5","z":"-1.75"}],"time":0.08333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"50.1794","y":"4.8869","z":"21.7238"}],"time":0.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-2.25","z":"-1.75"}],"time":0.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"44.56","y":"0.41","z":"22.29"}],"time":0.66667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-2.07","z":"-1.56"}],"time":0.66667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"14.2339","y":"-21.2077","z":"13.1361"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-1.14","z":"-1.98"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-15.0716","y":"-40.2199","z":"29.1959"}],"time":1.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":1.25,"color":-1,"interpolation":"catmullrom"},
            ],
            left_arm: [
                {"channel":"rotation","data_points":[{"x":"1.7814","y":"3.9332","z":"-45.3429"}],"time":0,"color":-1,"interpolation":"bezier","bezier_linked":true,"bezier_left_time":[0,-0.011,-0.026],"bezier_left_value":[27.38858,-8.74299,5.65723],"bezier_right_time":[0,0.011,0.026],"bezier_right_value":[-27.38858,8.74299,-5.65723]},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"40.5777","y":"-10","z":"-24.3194"}],"time":0.08333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-2.5","z":"-1.75"}],"time":0.08333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"50.1794","y":"-4.8869","z":"-21.7238"}],"time":0.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-2.25","z":"-1.75"}],"time":0.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"44.56","y":"-0.41","z":"-22.29"}],"time":0.66667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-2.07","z":"-1.56"}],"time":0.66667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"14.2339","y":"21.2077","z":"-13.1361"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-1.14","z":"-1.98"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-15.0716","y":"40.2199","z":"-29.1959"}],"time":1.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":1.25,"color":-1,"interpolation":"catmullrom"},
            ],
        }},
        fall_ground_walk_transition: {length: 1.5, loop: 'hold', bones: {
            right_arm: [
                {"channel":"rotation","data_points":[{"x":"-15.0716","y":"-40.2199","z":"29.1959"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"40.5777","y":"10","z":"24.3194"}],"time":0.08333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-2.5","z":"-1.75"}],"time":0.08333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"95.1794","y":"4.8869","z":"21.7238"}],"time":0.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-2.75","z":"-1.75"}],"time":0.375,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-1.63","z":"-1.69"}],"time":0.45833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-2.14","z":"-1.66"}],"time":0.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"44.56","y":"0.41","z":"22.29"}],"time":0.66667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-2.57","z":"-1.56"}],"time":0.70833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-1.05","z":"-1.84"}],"time":0.79167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-1.48","z":"-1.94"}],"time":0.875,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"14.2339","y":"-21.2077","z":"13.1361"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-1.64","z":"-1.98"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.34","z":"-0.41"}],"time":1.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.78","z":"-0.19"}],"time":1.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-15.0716","y":"-40.2199","z":"29.1959"}],"time":1.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-1.14","z":"0.08"}],"time":1.375,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":1.5,"color":-1,"interpolation":"catmullrom"},
            ],
            left_arm: [
                {"channel":"rotation","data_points":[{"x":"-15.0716","y":"40.2199","z":"-29.1959"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"40.5777","y":"-10","z":"-24.3194"}],"time":0.08333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-2.5","z":"-1.75"}],"time":0.08333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"95.1794","y":"-4.8869","z":"-21.7238"}],"time":0.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-2.75","z":"-1.75"}],"time":0.375,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-1.63","z":"-1.69"}],"time":0.45833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-2.14","z":"-1.66"}],"time":0.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"44.56","y":"-0.41","z":"-22.29"}],"time":0.66667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-2.49","z":"-1.61"}],"time":0.70833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.99","z":"-1.88"}],"time":0.79167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-1.43","z":"-1.97"}],"time":0.875,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"14.2339","y":"21.2077","z":"-13.1361"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-1.64","z":"-1.98"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.35","z":"-0.41"}],"time":1.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.79","z":"-0.19"}],"time":1.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-15.0716","y":"40.2199","z":"-29.1959"}],"time":1.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-1.14","z":"0.08"}],"time":1.375,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"-0.5","z":"0.25"}],"time":1.5,"color":-1,"interpolation":"catmullrom"},
            ],
        }},
        fp_idle: {length: 4, loop: 'loop', bones: {
            right_arm: [
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"-4.026","z":"-6.042"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"0.5","z":"0"}],"time":1.1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"63.1971","y":"-4.026","z":"-6.042"}],"time":1.2,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"63.3625","y":"-7.3827","z":"-7.1561"}],"time":2.1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"68.2435","y":"-1.7044","z":"-6.9707"}],"time":3,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1.5","z":"0"}],"time":3.1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"-2.5103","z":"-6.4948"}],"time":3.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"-4.026","z":"-6.042"}],"time":4,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1","z":"0"}],"time":4,"color":-1,"interpolation":"catmullrom"},
            ],
            left_arm: [
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"4.026","z":"6.042"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"63.1971","y":"4.026","z":"6.042"}],"time":0.8,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"0.5","z":"0"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"63.3625","y":"7.3827","z":"7.1561"}],"time":1.9,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1.5","z":"0"}],"time":2.9,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.7489","y":"1.747","z":"7.0711"}],"time":3.1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"2.5343","z":"6.5512"}],"time":3.6,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"4.026","z":"6.042"}],"time":4,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1","z":"0"}],"time":4,"color":-1,"interpolation":"catmullrom"},
            ],
            right_item: [
                {"channel":"rotation","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"scale","data_points":[{"x":"1","y":"1","z":"1"}],"time":0,"color":-1,"uniform":true,"interpolation":"linear"},
            ],
            left_item: [
                {"channel":"rotation","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"scale","data_points":[{"x":"1","y":"1","z":"1"}],"time":0,"color":-1,"uniform":true,"interpolation":"linear"},
            ],
            left_item2: [
                {"channel":"scale","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"uniform":true,"interpolation":"linear"},
            ],
        }},
        fp_walk: {length: 1, loop: 'loop', bones: {
            right_arm: [
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"-4.026","z":"-6.042"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"64.0974","y":"-0.6667","z":"-4.9402"}],"time":0.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"0.75","z":"0"}],"time":0.29167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"67.3795","y":"-4.951","z":"-8.3718"}],"time":0.375,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1.25","z":"0"}],"time":0.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"-4.026","z":"-6.042"}],"time":0.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1","z":"0"}],"time":0.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"0.75","z":"0"}],"time":0.66667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"64.0974","y":"-0.6667","z":"-4.9402"}],"time":0.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"67.3795","y":"-4.951","z":"-8.3718"}],"time":0.875,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1.25","z":"0"}],"time":0.91667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"-4.026","z":"-6.042"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1","z":"0"}],"time":1,"color":-1,"interpolation":"catmullrom"},
            ],
            right_item: [
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":0,"color":-1,"interpolation":"linear"},
            ],
            left_arm: [
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"4.026","z":"6.042"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"64.2064","y":"0.6678","z":"4.9371"}],"time":0.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"0.75","z":"0"}],"time":0.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1.25","z":"0"}],"time":0.375,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"66.3795","y":"4.951","z":"8.3718"}],"time":0.45833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"4.026","z":"6.042"}],"time":0.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1","z":"0"}],"time":0.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"0.75","z":"0"}],"time":0.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"64.2064","y":"0.6678","z":"4.9371"}],"time":0.79167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"66.3795","y":"4.951","z":"8.3718"}],"time":0.91667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1.25","z":"0"}],"time":0.91667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"4.026","z":"6.042"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1","z":"0"}],"time":1,"color":-1,"interpolation":"catmullrom"},
            ],
            left_item: [
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":0,"color":-1,"interpolation":"linear"},
            ],
            left_item2: [
                {"channel":"scale","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"uniform":true,"interpolation":"linear"},
            ],
        }},
        fp_run: {length: 0.66667, loop: 'loop', bones: {
            right_arm: [
                {"channel":"rotation","data_points":[{"x":"65","y":"-4","z":"-3"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"64.5","y":"-3","z":"-2.5"}],"time":0.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"0.9","z":"0"}],"time":0.16667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1.1","z":"0"}],"time":0.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.5","y":"-4.5","z":"-4"}],"time":0.29167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65","y":"-4","z":"-3"}],"time":0.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1","z":"0"}],"time":0.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"64.5","y":"-3","z":"-2.5"}],"time":0.45833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"0.9","z":"0"}],"time":0.54167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.5","y":"-4.5","z":"-4"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1.1","z":"0"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65","y":"-4","z":"-3"}],"time":0.66667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1","z":"0"}],"time":0.66667,"color":-1,"interpolation":"catmullrom"},
            ],
            right_item: [
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":0,"color":-1,"interpolation":"linear"},
            ],
            left_arm: [
                {"channel":"rotation","data_points":[{"x":"65","y":"4","z":"3"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"64.5","y":"3","z":"2.5"}],"time":0.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"0.9","z":"0"}],"time":0.16667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.5","y":"4.5","z":"4"}],"time":0.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1.1","z":"0"}],"time":0.29167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65","y":"4","z":"3"}],"time":0.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1","z":"0"}],"time":0.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"0.9","z":"0"}],"time":0.45833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"64.5","y":"3","z":"2.5"}],"time":0.54167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.5","y":"4.5","z":"4"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1.1","z":"0"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65","y":"4","z":"3"}],"time":0.66667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1","z":"0"}],"time":0.66667,"color":-1,"interpolation":"catmullrom"},
            ],
            left_item: [
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":0,"color":-1,"interpolation":"linear"},
            ],
            left_item2: [
                {"channel":"scale","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"uniform":true,"interpolation":"linear"},
            ],
        }},
        fp_jump: {length: 4, loop: 'loop', bones: {
            right_arm: [
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"-4.026","z":"-6.042"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"54.03","y":"-4.83","z":"-7.6"}],"time":0.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"-0.01","z":"0"}],"time":0.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"50.4755","y":"-5.3031","z":"-8.1743"}],"time":0.79167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"-0.32","z":"0"}],"time":0.79167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"63.3625","y":"-7.3827","z":"-7.1561"}],"time":1.66667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"0.5","z":"0"}],"time":1.79167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"68.2435","y":"-1.7044","z":"-6.9707"}],"time":2.70833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"-2.5103","z":"-6.4948"}],"time":3.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"-4.026","z":"-6.042"}],"time":4,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1","z":"0"}],"time":4,"color":-1,"interpolation":"catmullrom"},
            ],
            right_item: [
                {"channel":"rotation","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"scale","data_points":[{"x":"1","y":"1","z":"1"}],"time":0,"color":-1,"uniform":true,"interpolation":"linear"},
            ],
            left_arm: [
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"4.026","z":"6.042"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"53.8","y":"4.8","z":"7.57"}],"time":0.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"-0.02","z":"0"}],"time":0.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"50.1776","y":"5.2685","z":"8.1405"}],"time":0.79167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"-0.34","z":"0"}],"time":0.79167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"63.3625","y":"7.3827","z":"7.1561"}],"time":1.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"0.5","z":"0"}],"time":1.70833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.7489","y":"1.747","z":"7.0711"}],"time":2.79167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"2.5343","z":"6.5512"}],"time":3.29167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"4.026","z":"6.042"}],"time":4,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1","z":"0"}],"time":4,"color":-1,"interpolation":"catmullrom"},
            ],
            left_item: [
                {"channel":"rotation","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"scale","data_points":[{"x":"1","y":"1","z":"1"}],"time":0,"color":-1,"uniform":true,"interpolation":"linear"},
            ],
            left_item2: [
                {"channel":"scale","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"uniform":true,"interpolation":"linear"},
            ],
        }},
        fp_fall: {length: 2.25, loop: 'loop', bones: {
            right_arm: [
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"-4.026","z":"-6.042"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1.5","z":"0"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"71.1971","y":"-4.026","z":"-6.042"}],"time":0.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"76","y":"-7.3827","z":"-7.1561"}],"time":1.16667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"80","y":"-1.7044","z":"-6.9707"}],"time":1.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"3","z":"0"}],"time":1.58333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"84","y":"-2.5103","z":"-6.4948"}],"time":1.875,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"88","y":"-4.026","z":"-6.042"}],"time":2.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"4.5","z":"0"}],"time":2.25,"color":-1,"interpolation":"catmullrom"},
            ],
            right_item: [
                {"channel":"rotation","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"scale","data_points":[{"x":"1","y":"1","z":"1"}],"time":0,"color":-1,"uniform":true,"interpolation":"linear"},
            ],
            left_arm: [
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"4.026","z":"6.042"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"71.1971","y":"4.026","z":"6.042"}],"time":0.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1.5","z":"0"}],"time":0.54167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"76.3625","y":"7.3827","z":"7.1561"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"3","z":"0"}],"time":1.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"80.7489","y":"1.747","z":"7.0711"}],"time":1.58333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"84.6971","y":"2.5343","z":"6.5512"}],"time":1.95833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"88.6971","y":"4.026","z":"6.042"}],"time":2.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"4.5","z":"0"}],"time":2.25,"color":-1,"interpolation":"catmullrom"},
            ],
            left_item: [
                {"channel":"rotation","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"scale","data_points":[{"x":"1","y":"1","z":"1"}],"time":0,"color":-1,"uniform":true,"interpolation":"linear"},
            ],
            left_item2: [
                {"channel":"scale","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"uniform":true,"interpolation":"linear"},
            ],
        }},
        fp_fall_loop: {length: 4, loop: 'loop', bones: {
            right_arm: [
                {"channel":"rotation","data_points":[{"x":"88","y":"-4.026","z":"-6.042"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"4.5","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"4","z":"0"}],"time":1.08333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"86","y":"-4.026","z":"-6.042"}],"time":1.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"86","y":"-7.3827","z":"-7.1561"}],"time":2.08333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"88","y":"-1.7044","z":"-6.9707"}],"time":3,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"5","z":"0"}],"time":3.08333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"88","y":"-2.5103","z":"-6.4948"}],"time":3.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"88","y":"-4.026","z":"-6.042"}],"time":4,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"4.5","z":"0"}],"time":4,"color":-1,"interpolation":"catmullrom"},
            ],
            right_item: [
                {"channel":"rotation","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"scale","data_points":[{"x":"1","y":"1","z":"1"}],"time":0,"color":-1,"uniform":true,"interpolation":"linear"},
            ],
            left_arm: [
                {"channel":"rotation","data_points":[{"x":"88","y":"4.026","z":"6.042"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"4.5","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"86","y":"4.026","z":"6.042"}],"time":0.79167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"4","z":"0"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"86","y":"7.3827","z":"7.1561"}],"time":1.91667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"5","z":"0"}],"time":2.91667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"88","y":"1.747","z":"7.0711"}],"time":3.08333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"88","y":"2.5343","z":"6.5512"}],"time":3.58333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"88","y":"4.026","z":"6.042"}],"time":4,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"4.5","z":"0"}],"time":4,"color":-1,"interpolation":"catmullrom"},
            ],
            left_item: [
                {"channel":"rotation","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"scale","data_points":[{"x":"1","y":"1","z":"1"}],"time":0,"color":-1,"uniform":true,"interpolation":"linear"},
            ],
            left_item2: [
                {"channel":"scale","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"uniform":true,"interpolation":"linear"},
            ],
        }},
        fp_hitcombo1: {length: 4.04167, loop: 'hold', bones: {
            right_arm: [
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"-4.026","z":"-6.042"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"97.4356","y":"-9.049","z":"-17.1606"}],"time":0.04167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0.5","z":"0.25"}],"time":0.04167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-5.0573","y":"22.1218","z":"-63.5172"}],"time":0.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-1.5","y":"1.75","z":"-3.75"}],"time":0.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-0.7","y":"19.98","z":"-57.2"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-0.71","y":"1.7","z":"-3.4"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"73.5122","y":"-7.8534","z":"-10.1373"}],"time":1.04167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4.5","y":"1","z":"0"}],"time":1.04167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"63.1971","y":"-4.026","z":"-6.042"}],"time":1.45833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1","z":"0"}],"time":1.45833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"63.3625","y":"-7.3827","z":"-7.1561"}],"time":2.04167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"68.2435","y":"-1.7044","z":"-6.9707"}],"time":3.04167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1.5","z":"0"}],"time":3.04167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"-2.5103","z":"-6.4948"}],"time":3.54167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"-4.026","z":"-6.042"}],"time":4.04167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1","z":"0"}],"time":4.04167,"color":-1,"interpolation":"catmullrom"},
            ],
            right_item: [
                {"channel":"rotation","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"scale","data_points":[{"x":"1","y":"1","z":"1"}],"time":0,"color":-1,"uniform":true,"interpolation":"linear"},
            ],
            left_arm: [
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"4.026","z":"6.042"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"63.1971","y":"4.026","z":"6.042"}],"time":0.79167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"0.5","z":"0"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"63.3625","y":"7.3827","z":"7.1561"}],"time":1.875,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1.5","z":"0"}],"time":2.875,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.7489","y":"1.747","z":"7.0711"}],"time":3.08333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"2.5343","z":"6.5512"}],"time":3.58333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"4.026","z":"6.042"}],"time":4,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1","z":"0"}],"time":4,"color":-1,"interpolation":"catmullrom"},
            ],
            left_item: [
                {"channel":"rotation","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"scale","data_points":[{"x":"1","y":"1","z":"1"}],"time":0,"color":-1,"uniform":true,"interpolation":"linear"},
            ],
            left_item2: [
                {"channel":"scale","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"uniform":true,"interpolation":"linear"},
            ],
        }},
        fp_hitcombo2: {length: 4.04167, loop: 'hold', bones: {
            right_arm: [
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"-4.026","z":"-6.042"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"0.5","z":"0"}],"time":1.08333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"63.1971","y":"-4.026","z":"-6.042"}],"time":1.16667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"63.3625","y":"-7.3827","z":"-7.1561"}],"time":2.08333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"68.2435","y":"-1.7044","z":"-6.9707"}],"time":3,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1.5","z":"0"}],"time":3.08333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"-2.5103","z":"-6.4948"}],"time":3.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"-4.026","z":"-6.042"}],"time":4,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1","z":"0"}],"time":4,"color":-1,"interpolation":"catmullrom"},
            ],
            right_item: [
                {"channel":"rotation","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"scale","data_points":[{"x":"1","y":"1","z":"1"}],"time":0,"color":-1,"uniform":true,"interpolation":"linear"},
            ],
            left_arm: [
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"4.026","z":"6.042"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"97.4356","y":"9.049","z":"17.1606"}],"time":0.04167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0.5","z":"0.25"}],"time":0.04167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-5.0573","y":"-22.1218","z":"63.5172"}],"time":0.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"1.5","y":"1.75","z":"-3.75"}],"time":0.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-0.7","y":"-19.98","z":"57.2"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.71","y":"1.61","z":"-3.4"}],"time":0.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"73.7245","y":"12.1519","z":"7.4923"}],"time":1.04167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4.5","y":"0.5","z":"0"}],"time":1.04167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"63.1971","y":"4.026","z":"6.042"}],"time":1.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"0.5","z":"0"}],"time":1.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"63.3625","y":"7.3827","z":"7.1561"}],"time":2.04167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.7489","y":"1.747","z":"7.0711"}],"time":3.04167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1.5","z":"0"}],"time":3.04167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"2.5343","z":"6.5512"}],"time":3.54167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"4.026","z":"6.042"}],"time":4.04167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1","z":"0"}],"time":4.04167,"color":-1,"interpolation":"catmullrom"},
            ],
            left_item: [
                {"channel":"rotation","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"scale","data_points":[{"x":"1","y":"1","z":"1"}],"time":0,"color":-1,"uniform":true,"interpolation":"linear"},
            ],
            left_item2: [
                {"channel":"scale","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"uniform":true,"interpolation":"linear"},
            ],
        }},
        fp_hitcombo3: {length: 4.04167, loop: 'loop', bones: {
            right_arm: [
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"-4.026","z":"-6.042"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"122.9462","y":"25.5819","z":"-38.7612"}],"time":0.04167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"1","y":"2.5","z":"0.25"}],"time":0.04167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"8.204","y":"19.2267","z":"-69.3386"}],"time":0.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-2.75","y":"1","z":"-5"}],"time":0.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"7.96","y":"16.29","z":"-63.92"}],"time":0.79167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-2.2","y":"0.91","z":"-4.73"}],"time":0.79167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"63.1971","y":"-4.026","z":"-6.042"}],"time":1.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1","z":"0"}],"time":1.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"63.3625","y":"-7.3827","z":"-7.1561"}],"time":2.04167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"68.2435","y":"-1.7044","z":"-6.9707"}],"time":3.04167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1.5","z":"0"}],"time":3.04167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"-2.5103","z":"-6.4948"}],"time":3.54167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"-4.026","z":"-6.042"}],"time":4.04167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1","z":"0"}],"time":4.04167,"color":-1,"interpolation":"catmullrom"},
            ],
            right_item: [
                {"channel":"rotation","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"scale","data_points":[{"x":"1","y":"1","z":"1"}],"time":0,"color":-1,"uniform":true,"interpolation":"linear"},
            ],
            left_arm: [
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"4.026","z":"6.042"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"122.9462","y":"-25.5819","z":"38.7612"}],"time":0.04167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-1","y":"2.5","z":"0.25"}],"time":0.04167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"8.204","y":"-19.2267","z":"69.3386"}],"time":0.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"2.75","y":"1","z":"-5"}],"time":0.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"7.96","y":"-16.29","z":"63.92"}],"time":0.79167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"2.2","y":"0.85","z":"-4.73"}],"time":0.79167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"63.1971","y":"4.026","z":"6.042"}],"time":1.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"0.5","z":"0"}],"time":1.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"63.3625","y":"7.3827","z":"7.1561"}],"time":2.04167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.7489","y":"1.747","z":"7.0711"}],"time":3.04167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1.5","z":"0"}],"time":3.04167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"2.5343","z":"6.5512"}],"time":3.54167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"4.026","z":"6.042"}],"time":4.04167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1","z":"0"}],"time":4.04167,"color":-1,"interpolation":"catmullrom"},
            ],
            left_item: [
                {"channel":"rotation","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"scale","data_points":[{"x":"1","y":"1","z":"1"}],"time":0,"color":-1,"uniform":true,"interpolation":"linear"},
            ],
            left_item2: [
                {"channel":"scale","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"uniform":true,"interpolation":"linear"},
            ],
        }},
        fp_hitfalling: {length: 4.58333, loop: 'once', bones: {
            right_arm: [
                {"channel":"rotation","data_points":[{"x":"94.2309","y":"1.5979","z":"45.8157"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-0.75","y":"1","z":"-0.5"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"67.04","y":"14.35","z":"45.8157"}],"time":0.08333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-0.56","y":"1","z":"0.5"}],"time":0.08333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"9.3602","y":"14.0631","z":"45.8157"}],"time":0.16667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.5","y":"1","z":"2"}],"time":0.16667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-3.1398","y":"14.0631","z":"45.8157"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.5","y":"1","z":"2"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"2.96","y":"0.96","z":"1"}],"time":1.375,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"56.71","y":"-1.65","z":"0.26"}],"time":1.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"63.1971","y":"-4.026","z":"-6.042"}],"time":1.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1","z":"0"}],"time":1.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"63.3625","y":"-7.3827","z":"-7.1561"}],"time":2.58333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"68.2435","y":"-1.7044","z":"-6.9707"}],"time":3.58333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1.5","z":"0"}],"time":3.58333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"-2.5103","z":"-6.4948"}],"time":4.08333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"-4.026","z":"-6.042"}],"time":4.58333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1","z":"0"}],"time":4.58333,"color":-1,"interpolation":"catmullrom"},
            ],
            right_item: [
                {"channel":"rotation","data_points":[{"x":"-720","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":0,"color":-1,"interpolation":"catmullrom"},
            ],
            left_arm: [
                {"channel":"rotation","data_points":[{"x":"94.2309","y":"-1.5979","z":"-45.8157"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.75","y":"1","z":"2"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"67.04","y":"-14.35","z":"-45.8157"}],"time":0.08333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.56","y":"1","z":"2"}],"time":0.08333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"9.3602","y":"-14.0631","z":"-45.8157"}],"time":0.16667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-0.5","y":"1","z":"2"}],"time":0.16667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-3.1398","y":"-14.0631","z":"-45.8157"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-0.5","y":"1","z":"2"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-2.96","y":"0.57","z":"1"}],"time":1.375,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"56.71","y":"1.65","z":"-0.26"}],"time":1.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"63.1971","y":"4.026","z":"6.042"}],"time":1.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"0.5","z":"0"}],"time":1.75,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"63.3625","y":"7.3827","z":"7.1561"}],"time":2.58333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.7489","y":"1.747","z":"7.0711"}],"time":3.58333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1.5","z":"0"}],"time":3.58333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"2.5343","z":"6.5512"}],"time":4.08333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"4.026","z":"6.042"}],"time":4.58333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1","z":"0"}],"time":4.58333,"color":-1,"interpolation":"catmullrom"},
            ],
            left_item: [
                {"channel":"rotation","data_points":[{"x":"-720","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":0,"color":-1,"interpolation":"linear"},
            ],
            left_item2: [
                {"channel":"scale","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"uniform":true,"interpolation":"step"},
            ],
        }},
        fp_attack_falling: {length: 0.5, loop: 'once', bones: {
            right_arm: [
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"-4.026","z":"-6.042"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1","z":"1"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"86.13","y":"17.47","z":"31.86"}],"time":0.16667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.66","y":"1","z":"-0.5"}],"time":0.25,"color":-1,"interpolation":"linear"},
                {"channel":"rotation","data_points":[{"x":"94.7277","y":"26.5243","z":"47.8126"}],"time":0.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-0.75","y":"1","z":"-1.5"}],"time":0.5,"color":-1,"interpolation":"linear"},
            ],
            right_item: [
                {"channel":"rotation","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"scale","data_points":[{"x":"1","y":"1","z":"1"}],"time":0,"color":-1,"uniform":true,"interpolation":"linear"},
            ],
            left_arm: [
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"4.026","z":"6.042"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1","z":"1"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"86.13","y":"-17.47","z":"-31.86"}],"time":0.16667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-0.66","y":"1","z":"1"}],"time":0.25,"color":-1,"interpolation":"linear"},
                {"channel":"rotation","data_points":[{"x":"94.7277","y":"-26.5243","z":"-47.8126"}],"time":0.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.75","y":"1","z":"0"}],"time":0.5,"color":-1,"interpolation":"linear"},
            ],
            left_item: [
                {"channel":"rotation","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"scale","data_points":[{"x":"1","y":"1","z":"1"}],"time":0,"color":-1,"uniform":true,"interpolation":"linear"},
            ],
            left_item2: [
                {"channel":"scale","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"uniform":true,"interpolation":"linear"},
            ],
        }},
        fp_attack_falling_loop: {length: 1.5, loop: 'loop', bones: {
            right_arm: [
                {"channel":"rotation","data_points":[{"x":"94.7277","y":"26.5243","z":"47.8126"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-0.75","y":"1","z":"-1.5"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"rotation","data_points":[{"x":"91.0146","y":"24.2102","z":"44.8548"}],"time":0.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"88.9644","y":"29.4493","z":"45.3025"}],"time":0.58333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"87.342","y":"26.6652","z":"40.3178"}],"time":0.91667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"95.4917","y":"25.3973","z":"49.5484"}],"time":1.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"94.7277","y":"26.5243","z":"47.8126"}],"time":1.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-0.75","y":"1","z":"-1.5"}],"time":1.5,"color":-1,"interpolation":"linear"},
            ],
            right_item: [
                {"channel":"rotation","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"scale","data_points":[{"x":"1","y":"1","z":"1"}],"time":0,"color":-1,"uniform":true,"interpolation":"linear"},
            ],
            left_arm: [
                {"channel":"rotation","data_points":[{"x":"94.7277","y":"-26.5243","z":"-47.8126"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.75","y":"1","z":"1"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"rotation","data_points":[{"x":"91.0146","y":"-24.2102","z":"-44.8548"}],"time":0.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"88.9644","y":"-29.4493","z":"-45.3025"}],"time":0.58333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"87.342","y":"-26.6652","z":"-40.3178"}],"time":0.91667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"95.4917","y":"-25.3973","z":"-49.5484"}],"time":1.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"94.7277","y":"-26.5243","z":"-47.8126"}],"time":1.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.75","y":"1","z":"1"}],"time":1.5,"color":-1,"interpolation":"linear"},
            ],
            left_item: [
                {"channel":"rotation","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"scale","data_points":[{"x":"1","y":"1","z":"1"}],"time":0,"color":-1,"uniform":true,"interpolation":"linear"},
            ],
            left_item2: [
                {"channel":"scale","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"uniform":true,"interpolation":"linear"},
            ],
        }},
        fp_random_left: {length: 3.33333, loop: 'loop', bones: {
            right_arm: [
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"-4.026","z":"-6.042"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"0.5","z":"0"}],"time":1.08333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"63.1971","y":"-4.026","z":"-6.042"}],"time":1.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"63.3625","y":"-7.3827","z":"-7.1561"}],"time":2.08333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"68.2435","y":"-1.7044","z":"-6.9707"}],"time":2.79167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1.5","z":"0"}],"time":2.875,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"-4.026","z":"-6.042"}],"time":3.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1","z":"0"}],"time":3.33333,"color":-1,"interpolation":"catmullrom"},
            ],
            right_item: [
                {"channel":"rotation","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"scale","data_points":[{"x":"1","y":"1","z":"1"}],"time":0,"color":-1,"uniform":true,"interpolation":"linear"},
            ],
            left_arm: [
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"4.026","z":"6.042"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"73.9","y":"-4.33","z":"-57.35"}],"time":0.45833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"75.4348","y":"-5.866","z":"-70.7277"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"0.5","z":"0"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"111.7177","y":"-7.1143","z":"-78.8991"}],"time":1.54167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"0.72","z":"-5"}],"time":1.54167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"79.5129","y":"1.4869","z":"20.4043"}],"time":1.91667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-2.75","y":"0.93","z":"-4.22"}],"time":1.91667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"80.1567","y":"-3.928","z":"-9.1209"}],"time":2.58333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-2.75","y":"0.93","z":"-4.22"}],"time":2.58333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"4.026","z":"6.042"}],"time":3.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1","z":"0"}],"time":3.33333,"color":-1,"interpolation":"catmullrom"},
            ],
            left_item: [
                {"channel":"rotation","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"step"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":0,"color":-1,"interpolation":"step"},
                {"channel":"scale","data_points":[{"x":"1","y":"1","z":"1"}],"time":0,"color":-1,"uniform":true,"interpolation":"linear"},
                {"channel":"rotation","data_points":[{"x":"0","y":"0","z":"0"}],"time":1.70833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":1.70833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-360.1689","y":"74.0419","z":"38.0709"}],"time":2.04167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":2.375,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-720","y":"0","z":"0"}],"time":2.5,"color":-1,"interpolation":"catmullrom"},
            ],
            left_item2: [
                {"channel":"scale","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"uniform":true,"interpolation":"linear"},
            ],
        }},
        fp_random_right: {length: 3.33333, loop: 'loop', bones: {
            right_arm: [
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"-4.026","z":"-6.042"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"73.9","y":"4.33","z":"57.35"}],"time":0.45833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"75.4348","y":"5.866","z":"70.7277"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"0.5","z":"0"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"111.7177","y":"7.1143","z":"78.8991"}],"time":1.54167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"0.72","z":"-5"}],"time":1.54167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"79.5129","y":"-1.4869","z":"-20.4043"}],"time":1.91667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"2.75","y":"0.93","z":"-4.22"}],"time":1.91667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"80.1567","y":"3.928","z":"9.1209"}],"time":2.58333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"2.75","y":"0.93","z":"-4.22"}],"time":2.58333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"-4.026","z":"-6.042"}],"time":3.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1","z":"0"}],"time":3.33333,"color":-1,"interpolation":"catmullrom"},
            ],
            right_item: [
                {"channel":"rotation","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"step"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":0,"color":-1,"interpolation":"step"},
                {"channel":"scale","data_points":[{"x":"1","y":"1","z":"1"}],"time":0,"color":-1,"uniform":true,"interpolation":"linear"},
                {"channel":"rotation","data_points":[{"x":"0","y":"0","z":"0"}],"time":1.70833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":1.70833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-360.1689","y":"-74.0419","z":"-38.0709"}],"time":2.04167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":2.375,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-720","y":"0","z":"0"}],"time":2.5,"color":-1,"interpolation":"catmullrom"},
            ],
            left_arm: [
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"4.026","z":"6.042"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"63.1971","y":"4.026","z":"6.042"}],"time":0.79167,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"0.5","z":"0"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"63.3625","y":"7.3827","z":"7.1561"}],"time":1.91667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1.5","z":"0"}],"time":2.70833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.7489","y":"1.747","z":"7.0711"}],"time":2.875,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"4.026","z":"6.042"}],"time":3.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1","z":"0"}],"time":3.33333,"color":-1,"interpolation":"catmullrom"},
            ],
            left_item: [
                {"channel":"rotation","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"step"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":0,"color":-1,"interpolation":"step"},
                {"channel":"scale","data_points":[{"x":"1","y":"1","z":"1"}],"time":0,"color":-1,"uniform":true,"interpolation":"linear"},
            ],
            left_item2: [
                {"channel":"scale","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"uniform":true,"interpolation":"linear"},
            ],
        }},
        fp_embainhar: {length: 2.5, loop: 'hold', bones: {
            right_arm: [
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"-4.026","z":"-6.042"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"81.1058","y":"0.9843","z":"1.0577"}],"time":0.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.25","y":"1","z":"0"}],"time":0.25,"color":-1,"interpolation":"bezier","bezier_linked":true,"bezier_left_time":[-0.20391,-0.22183,-0.24691],"bezier_left_value":[-0.03333,-0.03333,0],"bezier_right_time":[0.20391,0.22183,0.24691],"bezier_right_value":[0.03333,0.03333,0]},
                {"channel":"rotation","data_points":[{"x":"3.0369","y":"6.1893","z":"0.9873"}],"time":0.41667,"color":-1,"interpolation":"bezier","bezier_linked":true,"bezier_left_time":[-0.09283,-0.1,-0.1],"bezier_left_value":[16.8719,0,0],"bezier_right_time":[0.09283,0.1,0.1],"bezier_right_value":[-16.8719,0,0]},
                {"channel":"rotation","data_points":[{"x":"0","y":"0","z":"0"}],"time":0.875,"color":-1,"interpolation":"bezier","bezier_linked":true,"bezier_left_time":[-0.1,-0.1,-0.1],"bezier_left_value":[0,0,0],"bezier_right_time":[0.1,0.1,0.1],"bezier_right_value":[0,0,0]},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"0"}],"time":0.875,"color":-1,"interpolation":"bezier","bezier_linked":true,"bezier_left_time":[-0.27199,-0.35441,-0.32216],"bezier_left_value":[-0.56667,-0.5,-0.43333],"bezier_right_time":[0.27199,0.35441,0.32216],"bezier_right_value":[0.56667,0.5,0.43333]},
                {"channel":"rotation","data_points":[{"x":"0","y":"0","z":"0"}],"time":1.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"7.5","y":"0","z":"0"}],"time":1.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-7.5","y":"0","z":"0"}],"time":1.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"0","y":"0","z":"0"}],"time":1.79167,"color":-1,"interpolation":"catmullrom"},
            ],
            right_item: [
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"scale","data_points":[{"x":"1","y":"1","z":"1"}],"time":0,"color":-1,"uniform":true,"interpolation":"step"},
                {"channel":"rotation","data_points":[{"x":"0","y":"0","z":"0"}],"time":0.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"scale","data_points":[{"x":"0","y":"0","z":"0"}],"time":0.41667,"color":-1,"uniform":true,"interpolation":"linear"},
                {"channel":"rotation","data_points":[{"x":"-180","y":"0","z":"0"}],"time":0.45833,"color":-1,"interpolation":"catmullrom"},
            ],
            left_arm: [
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"4.026","z":"6.042"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"84.2435","y":"4.7612","z":"10.9904"}],"time":0.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"1","z":"0"}],"time":0.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"84.2435","y":"4.7612","z":"10.9904"}],"time":0.45833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"1.9322","y":"12.493","z":"41.0956"}],"time":0.58333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"2.5","y":"-0.31","z":"-3.59"}],"time":0.58333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"1.9322","y":"12.493","z":"41.0956"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"2.5","y":"-0.31","z":"-3.59"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"37.6115","y":"-28.8317","z":"109.5424"}],"time":1.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-2","y":"1","z":"-4"}],"time":1.33333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"37.6115","y":"-28.8317","z":"109.5424"}],"time":1.5,"color":-1,"interpolation":"bezier","bezier_linked":true,"bezier_left_time":[-0.01,-0.1,-0.1],"bezier_left_value":[-46.2461,0,0],"bezier_right_time":[0.01,0.1,0.1],"bezier_right_value":[46.2461,0,0]},
                {"channel":"position","data_points":[{"x":"-2","y":"1","z":"-1.5"}],"time":1.5,"color":-1,"interpolation":"bezier","bezier_linked":true,"bezier_left_time":[-0.02,-0.1,-0.1],"bezier_left_value":[-0.68798,-0.06853,-0.61482],"bezier_right_time":[0.02,0.1,0.1],"bezier_right_value":[0.68798,0.06853,0.61482]},
                {"channel":"rotation","data_points":[{"x":"77.6251","y":"-7.3171","z":"89.4251"}],"time":1.66667,"color":-1,"interpolation":"bezier","bezier_linked":true,"bezier_left_time":[-0.1,-0.1,-0.1],"bezier_left_value":[0,0,0],"bezier_right_time":[0.1,0.1,0.1],"bezier_right_value":[0,0,0]},
                {"channel":"position","data_points":[{"x":"1","y":"2","z":"-5"}],"time":1.66667,"color":-1,"interpolation":"bezier","bezier_linked":true,"bezier_left_time":[-0.1,-0.1,-0.1],"bezier_left_value":[0,0,0],"bezier_right_time":[0.1,0.1,0.1],"bezier_right_value":[0,0,0]},
                {"channel":"rotation","data_points":[{"x":"77.6251","y":"-7.3171","z":"89.4251"}],"time":1.83333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.7","y":"2","z":"-1.85"}],"time":1.83333,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"2.39","y":"1","z":"-1.85"}],"time":1.91667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"1.9322","y":"12.493","z":"41.0956"}],"time":2,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"2.5","y":"1","z":"-3.59"}],"time":2,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"1.9322","y":"12.493","z":"41.0956"}],"time":2.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"2.5","y":"1","z":"-3.59"}],"time":2.20833,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"10.9926","y":"6.1389","z":"-2.0858"}],"time":2.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.25","y":"1","z":"-0.55"}],"time":2.41667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"0","y":"0","z":"0"}],"time":2.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"0"}],"time":2.5,"color":-1,"interpolation":"catmullrom"},
            ],
            left_item: [
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"scale","data_points":[{"x":"1","y":"1","z":"1"}],"time":0,"color":-1,"uniform":true,"interpolation":"step"},
                {"channel":"rotation","data_points":[{"x":"0","y":"0","z":"0"}],"time":0.16667,"color":-1,"interpolation":"linear"},
                {"channel":"rotation","data_points":[{"x":"-177.5","y":"0","z":"0"}],"time":0.45833,"color":-1,"interpolation":"linear"},
                {"channel":"scale","data_points":[{"x":"0","y":"0","z":"0"}],"time":0.58333,"color":-1,"uniform":true,"interpolation":"step"},
            ],
            left_item2: [
                {"channel":"scale","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"uniform":true,"interpolation":"step"},
                {"channel":"rotation","data_points":[{"x":"46.649","y":"8.6117","z":"-28.8531"}],"time":1.5,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":1.5,"color":-1,"interpolation":"linear"},
                {"channel":"scale","data_points":[{"x":"1","y":"1","z":"1"}],"time":1.5,"color":-1,"uniform":true,"interpolation":"step"},
                {"channel":"rotation","data_points":[{"x":"-35.027","y":"7.961","z":"-72.3243"}],"time":1.66667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"-180","y":"0","z":"0"}],"time":1.91667,"color":-1,"interpolation":"catmullrom"},
                {"channel":"scale","data_points":[{"x":"0","y":"0","z":"0"}],"time":2.04167,"color":-1,"uniform":true,"interpolation":"step"},
            ],
        }},
        fp_skill3: {length: 5.125, loop: 'once', bones: {
            right_arm: [
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"-4.026","z":"-6.042"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"62.2717","y":"4.1903","z":"-82.2122"}],"time":0.66667,"color":-1,"interpolation":"step"},
                {"channel":"position","data_points":[{"x":"0","y":"1","z":"0"}],"time":0.66667,"color":-1,"interpolation":"step"},
                {"channel":"rotation","data_points":[{"x":"9.3602","y":"14.0631","z":"45.8157"}],"time":2.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0.5","y":"1","z":"0"}],"time":2.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"7","y":"14.0631","z":"45.8157"}],"time":3.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"-4.026","z":"-6.042"}],"time":5.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1","z":"0"}],"time":5.125,"color":-1,"interpolation":"catmullrom"},
            ],
            right_item: [
                {"channel":"rotation","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"scale","data_points":[{"x":"1","y":"1","z":"1"}],"time":0,"color":-1,"uniform":true,"interpolation":"step"},
                {"channel":"rotation","data_points":[{"x":"27.5","y":"-6.6486","z":"-3.4787"}],"time":0.66667,"color":-1,"interpolation":"step"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":0.66667,"color":-1,"interpolation":"linear"},
                {"channel":"scale","data_points":[{"x":"1","y":"1","z":"1"}],"time":0.66667,"color":-1,"uniform":true,"interpolation":"step"},
                {"channel":"rotation","data_points":[{"x":"0","y":"0","z":"0"}],"time":2.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":2.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"scale","data_points":[{"x":"1","y":"1","z":"1"}],"time":2.125,"color":-1,"uniform":true,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"0","y":"0","z":"0"}],"time":5.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":5.125,"color":-1,"interpolation":"catmullrom"},
            ],
            left_arm: [
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"4.026","z":"6.042"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"62.2717","y":"-4.1903","z":"82.2122"}],"time":0.66667,"color":-1,"interpolation":"step"},
                {"channel":"position","data_points":[{"x":"0","y":"1","z":"0"}],"time":0.66667,"color":-1,"interpolation":"step"},
                {"channel":"rotation","data_points":[{"x":"9.3602","y":"-14.0631","z":"-45.8157"}],"time":2.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-0.5","y":"1","z":"0"}],"time":2.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"7","y":"-14.0631","z":"-45.8157"}],"time":3.625,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"65.6971","y":"4.026","z":"6.042"}],"time":5.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1","z":"0"}],"time":5.125,"color":-1,"interpolation":"catmullrom"},
            ],
            left_item: [
                {"channel":"rotation","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":0,"color":-1,"interpolation":"linear"},
                {"channel":"scale","data_points":[{"x":"1","y":"1","z":"1"}],"time":0,"color":-1,"uniform":true,"interpolation":"step"},
                {"channel":"rotation","data_points":[{"x":"27.5","y":"6.6486","z":"3.4787"}],"time":0.66667,"color":-1,"interpolation":"step"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":0.66667,"color":-1,"interpolation":"linear"},
                {"channel":"scale","data_points":[{"x":"1","y":"1","z":"1"}],"time":0.66667,"color":-1,"uniform":true,"interpolation":"step"},
                {"channel":"rotation","data_points":[{"x":"0","y":"0","z":"0"}],"time":2.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":2.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"scale","data_points":[{"x":"1","y":"1","z":"1"}],"time":2.125,"color":-1,"uniform":true,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"0","y":"0","z":"0"}],"time":5.125,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":5.125,"color":-1,"interpolation":"linear"},
            ],
            left_item2: [
                {"channel":"scale","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"uniform":true,"interpolation":"step"},
            ],
        }},
        fp_defend_start: {length: 0.25, loop: 'once', bones: {
            right_arm: [
                {"channel":"rotation","data_points":[{"x":"-15.0716","y":"-40.2199","z":"29.1959"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"86.7192","y":"23.2149","z":"52.3187"}],"time":0.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1","z":"-1.25"}],"time":0.25,"color":-1,"interpolation":"catmullrom"},
            ],
            right_item: [
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":0,"color":-1,"interpolation":"linear"},
            ],
            left_arm: [
                {"channel":"rotation","data_points":[{"x":"-15.0716","y":"40.2199","z":"-29.1959"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1","z":"0"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"86.7192","y":"-23.2149","z":"-52.3187"}],"time":0.25,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1","z":"-3.75"}],"time":0.25,"color":-1,"interpolation":"catmullrom"},
            ],
            left_item: [
                {"channel":"position","data_points":[{"x":"0","y":"0","z":"-5"}],"time":0,"color":-1,"interpolation":"linear"},
            ],
            left_item2: [
                {"channel":"scale","data_points":[{"x":"0","y":"0","z":"0"}],"time":0,"color":-1,"uniform":true,"interpolation":"linear"},
            ],
        }},
        fp_defend_loop: {length: 3, loop: 'loop', bones: {
            right_arm: [
                {"channel":"rotation","data_points":[{"x":"86.7192","y":"23.2149","z":"52.3187"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"4","y":"1","z":"-1.25"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"85.4684","y":"28.0337","z":"49.1774"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"85.5282","y":"26.047","z":"55.0432"}],"time":2,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"86.7192","y":"23.2149","z":"52.3187"}],"time":3,"color":-1,"interpolation":"catmullrom"},
            ],
            left_arm: [
                {"channel":"rotation","data_points":[{"x":"86.7192","y":"-23.2149","z":"-52.3187"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"position","data_points":[{"x":"-4","y":"1","z":"-3.75"}],"time":0,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"85.2935","y":"-23.3346","z":"-55.0371"}],"time":1,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"86.374","y":"-23.5163","z":"-57.7545"}],"time":2,"color":-1,"interpolation":"catmullrom"},
                {"channel":"rotation","data_points":[{"x":"86.7192","y":"-23.2149","z":"-52.3187"}],"time":3,"color":-1,"interpolation":"catmullrom"},
            ],
        }},
        // END PRESETS
    };

    const normalize = name => name.trim().toLowerCase();
    const clone = value => JSON.parse(JSON.stringify(value));
    const rounded = value => Math.round(value * 1000000) / 1000000;
    const clamp = (value, min, max) => Math.max(min, Math.min(max, value));
    const neutral = channel => channel === 'scale' ? 1 : 0;
    const options = entries => Object.fromEntries(entries.map(name => [name, name]));
    const check = (label, value = true) => ({type: 'checkbox', label, value});
    const number = (label, value, min, max, step) => ({type: 'number', label, value, min, max, step});
    const select = (label, value, values) => ({type: 'select', label, value, options: values});
    const valid = () => Modes.animate && !!Project;
    const previewArms = new WeakMap();
    let actions = [], dialogs = new Set(), camera = null, live = null, poll = null, pending = null, bridgeFs = null;
    let settings = {x: 0, y: 4, z: 2, yaw: 0, pitch: 0, roll: 0, follow: 0, fov: 70, hands: true};

    function toast(message) {
        Blockbench.showQuickMessage(message, 3200);
    }

    function safely(task) {
        try { return task(); }
        catch (error) {
            toast(error.message);
            console.error('[Fighting Arts Animation]', error);
            return false;
        }
    }

    function dialog(config) {
        const instance = new Dialog({...config, onClose() { dialogs.delete(instance); }});
        dialogs.add(instance);
        instance.show();
    }

    function groupMap(mapping) {
        const result = {};
        for (const [name, actual] of Object.entries(mapping)) {
            const matches = Group.all.filter(group => normalize(group.name) === normalize(actual));
            if (matches.length > 1) throw new Error(`Nome de grupo ambíguo: ${actual}.`);
            if (matches.length) result[name] = matches[0];
        }
        if (new Set(Object.values(result)).size !== Object.keys(result).length) {
            throw new Error('Use um grupo diferente para cada faixa da base.');
        }
        return result;
    }

    function readProjectClip(animation) {
        const bones = {};
        for (const animator of Object.values(animation.animators)) {
            if (animator.type !== 'bone' || !animator.keyframes.length) continue;
            bones[normalize(animator.name)] = animator.keyframes.filter(key => channels.includes(key.channel))
                .map(key => key.getUndoCopy(true));
        }
        return {length: animation.length, loop: animation.loop, bones};
    }

    function transformPoint(value, from, to, ratio) {
        if (from === to && ratio === 1) return value;
        if (ratio === 0) return to;
        const number = Number(value ?? 0);
        if (Number.isFinite(number)) return rounded(to + (number - from) * ratio);
        return processMolangReturn(String(value), expression => `${to} + ((${expression.trim() || '0'}) - ${from}) * ${ratio}`);
    }

    function retimeKey(key, time, timeRatio, gains) {
        const copy = clone(key);
        delete copy.uuid;
        copy.time = rounded(time);
        for (const direction of ['left', 'right']) {
            const timeKey = `bezier_${direction}_time`, valueKey = `bezier_${direction}_value`;
            if (copy[timeKey]) copy[timeKey] = copy[timeKey].map(value => value * timeRatio);
            if (copy[valueKey]) copy[valueKey] = copy[valueKey].map((value, axis) => value * gains[axis]);
        }
        return copy;
    }

    function scaleKey(key, time, timeRatio, gains, from, to) {
        const copy = retimeKey(key, time, timeRatio, gains);
        if (gains.some(value => value !== 1) || from.some((value, axis) => value !== to[axis])) {
            copy.data_points = copy.data_points.map(point => Object.fromEntries(axes.map((axis, index) => [axis,
                transformPoint(point[axis], from[index], to[index], gains[index])])));
        }
        return copy;
    }

    function keysOf(clip, bone, channel) {
        return (clip.bones[bone] || []).filter(key => key.channel === channel).sort((a, b) => a.time - b.time);
    }

    function firstPose(clip, bone, channel) {
        const point = keysOf(clip, bone, channel)[0]?.data_points[0];
        return axes.map(axis => point?.[axis] == null ? neutral(channel) : Number(point[axis]));
    }

    function adapt(clip) {
        const bones = {};
        for (const item of items) {
            bones[item] = clone(bundled.fp_idle.bones[item] || []);
        }
        for (const arm of arms) {
            bones[arm] = channels.flatMap(channel => {
                const source = keysOf(clip, arm, channel);
                if (channel === 'scale') return clone(source);
                const to = firstPose(bundled.fp_idle, arm, channel);
                const from = firstPose(bundled.idle, arm, channel);
                if (!source.length) return [frame(channel, 0, to)];
                // Amortece a rotação do corpo e conserva o balanço lateral e vertical das mãos.
                const gain = channel === 'position' ? 0.44 : 0.55;
                return source.map(key => scaleKey(key, key.time, 1, [gain, gain, gain], from, to));
            });
        }
        return {bones, length: clip.length, loop: clip.loop};
    }

    function frame(channel, time, values) {
        return {channel, time: rounded(time), interpolation: 'linear',
            data_points: [Object.fromEntries(axes.map((axis, index) => [axis, rounded(values[index])]))]};
    }

    function getBase(name, fromProject) {
        const local = fromProject && Animation.all.find(clip => normalize(clip.name) === name);
        if (local) return readProjectClip(local);
        const variant = variants[name];
        if (!variant) return bundled[name];
        const localVariant = fromProject && Animation.all.find(clip => normalize(clip.name) === variant);
        return adapt(localVariant ? readProjectClip(localVariant) : bundled[variant]);
    }

    function firstPersonBaseNames() {
        return [...Object.keys(bundled).filter(name => name.startsWith('fp_')), ...Object.keys(variants)];
    }

    function firstPersonReferences(clip) {
        const shortName = animation => normalize(animation.name).split('.').at(-1);
        const project = Animation.all.filter(animation => animation !== clip && shortName(animation).startsWith('fp_'))
            .map(animation => ({id: `project/${animation.uuid}`, name: shortName(animation), label: `${animation.name} · Projeto`, animation}));
        const library = firstPersonBaseNames().map(name => ({id: `library/${name}`, name, label: `${name} · Biblioteca`}));
        const entries = [...project, ...library];
        const aliases = {idle2: 'fp_idle', hit_combo1: 'fp_hitcombo1', hit_combo2: 'fp_hitcombo2', hit_combo3: 'fp_hitcombo3',
            hit_falling: 'fp_hitfalling', exit_mode: 'fp_embainhar', exit_mode_simple: 'fp_embainhar'};
        const name = shortName(clip);
        const preferred = aliases[name] || (name.startsWith('fp_') ? name : `fp_${name}`);
        const automatic = entries.find(entry => entry.name === preferred) || entries.find(entry => entry.name === 'fp_idle');
        return {entries, automatic};
    }

    function adaptFirstPersonDialog() {
        const clip = Animation.selected;
        const {entries, automatic} = firstPersonReferences(clip);
        const references = Object.fromEntries([['auto', `Automática · ${automatic.label}`], ['none', 'Nenhuma base'],
            ...entries.map(entry => [entry.id, entry.label])]);
        const usesBase = config => config.reference !== 'none';
        const form = {
            reference: select('Referência de primeira pessoa', 'auto', references),
            rotation: number('Movimento de rotação dos braços em %', 55, 0, 200, 1),
            position: number('Movimento de posição dos braços em %', 44, 0, 200, 1),
            items: {...check('Adaptar os encaixes dos itens'), condition: usesBase},
            stabilize: {...check('Estabilizar o movimento do corpo e do torso'), condition: usesBase},
            preview: check('Abrir a câmera em primeira pessoa'),
        };
        for (const name of [...arms, ...items]) {
            form[`map_${name}`] = {label: `Grupo para ${name}`, type: 'text', value: name,
                ...(items.includes(name) && {condition: config => usesBase(config) && config.items})};
        }
        dialog({id: 'faa_adapt_first_person', title: `Adaptar para primeira pessoa → ${clip.name}`, width: 560, form,
            onConfirm: config => safely(() => {
                const reference = config.reference === 'auto' ? automatic : entries.find(entry => entry.id === config.reference);
                adaptFirstPerson(config, clip, reference);
            })});
    }

    function resolvedPoint(key, index = 0) {
        Timeline.time = key.time;
        Animator.resetLastValues();
        return axes.map(axis => {
            const value = key.calc(axis, index);
            return Number.isFinite(value) ? value : neutral(key.channel);
        });
    }

    function adaptFirstPerson(config, clip, reference) {
        if (!valid() || clip !== Animation.selected || !Animation.all.includes(clip)) {
            throw new Error('Selecione a animação que você quer adaptar.');
        }
        const useBase = config.reference !== 'none';
        if (useBase && (!reference || (reference.animation && !Animation.all.includes(reference.animation)))) {
            throw new Error('Selecione uma referência de primeira pessoa disponível.');
        }
        const selectedGroups = useBase && config.items ? [...arms, ...items] : arms;
        const groups = groupMap(Object.fromEntries(selectedGroups.map(name => [name, config[`map_${name}`] || name])));
        const mappedArms = arms.map(name => groups[name]).filter(Boolean);
        if (!mappedArms.length) throw new Error('O rig precisa de pelo menos um grupo de braço.');
        const pose = useBase ? (reference.animation ? readProjectClip(reference.animation) : getBase(reference.name, false)) : null;
        const scratch = pose && new Animation({name: 'preview', length: pose.length, loop: pose.loop, scope: clip.scope});
        const edits = [];
        const lastTime = Timeline.time;
        try {
            for (const [name, group] of Object.entries(groups)) {
                const original = clip.animators[group.uuid];
                const basis = scratch?.getBoneAnimator(group);
                for (const channel of channels) {
                    const keys = (original?.[channel] || []).slice().sort((a, b) => a.time - b.time);
                    const gain = arms.includes(name) ? config[channel] / 100 : 1;
                    if (!pose && (!keys.length || channel === 'scale' || gain === 1)) continue;
                    const referenceGroup = reference?.animation ? normalize(group.name) : name;
                    const referenceKey = pose && (keysOf(pose, referenceGroup, channel)[0] || keysOf(bundled.fp_idle, name, channel)[0]);
                    if (channel === 'scale' && (keys.length || !referenceKey)) continue;
                    if (!referenceKey && items.includes(name)) continue;
                    const startingPose = keys.length ? resolvedPoint(keys[0]) : [0, 0, 0];
                    const anchor = referenceKey ? resolvedPoint(basis.addKeyframe(referenceKey)) : startingPose;
                    if (!keys.length) {
                        edits.push({group, channel, keys: [frame(channel, 0, anchor)], keep: []});
                        continue;
                    }
                    const gains = [gain, gain, gain];
                    const transfers = keys.map(key => {
                        const data = scaleKey(key.getUndoCopy(true), key.time, 1, gains, startingPose, anchor);
                        data.time = key.time;
                        return {data, matched: key};
                    });
                    edits.push({group, channel, transfers});
                }
            }
            if (pose && config.stabilize) {
                const parents = new Set();
                for (const arm of mappedArms) for (let group = arm.parent; group instanceof Group; group = group.parent) {
                    if (['body', 'torso'].includes(normalize(group.name)) && !mappedArms.includes(group)) parents.add(group);
                }
                for (const group of parents) for (const channel of ['position', 'rotation']) {
                    if (!clip.animators[group.uuid]?.[channel]?.length) continue;
                    const key = keysOf(pose, normalize(group.name), channel)[0];
                    const anchor = key ? resolvedPoint(scratch.getBoneAnimator(group).addKeyframe(key)) : [0, 0, 0];
                    edits.push({group, channel, keys: [frame(channel, 0, anchor)], keep: []});
                }
            }
        } finally {
            Timeline.time = lastTime;
        }
        if (edits.length) commitAnimation(clip, clip.length, edits, false, adaptAction);
        previewArms.set(Project, new Set(mappedArms.map(group => group.uuid)));
        if (config.preview) enterCamera();
        if (edits.length) toast(useBase ? `Primeira pessoa aplicada com ${reference.name}. Ctrl+Z para desfazer.`
            : 'Movimento ajustado a partir da pose atual. Ctrl+Z para desfazer.');
    }

    function sampleSourceTime(time, start, end, duration, sourceLength) {
        if (Math.abs(time - end) < 0.000001) return sourceLength;
        const elapsed = Math.max(0, time - start);
        const cycle = elapsed / duration;
        if (Math.abs(elapsed - Math.round(cycle) * duration) < 0.000001) return 0;
        return (cycle - Math.floor(cycle)) * sourceLength;
    }

    function copyRelativeArmKeys(form, reference, existing, channel, keys, duration, timeRatio, gain) {
        const original = existing?.[channel] || [];
        const exactTimes = new Map(original.map(key => [rounded(key.time), key]));
        const gains = axes.map(axis => form[axis] ? gain : 0);
        const source = keys.map(key => reference.addKeyframe(key));
        Timeline.time = source[0].time;
        Animator.resetLastValues();
        const baseline = axes.map(axis => source[0].calc(axis, 0));
        const offsets = source.map(key => {
            Timeline.time = key.time;
            return key.data_points.map((_, point) => {
                Animator.resetLastValues();
                return axes.map((axis, index) => rounded((key.calc(axis, point) - baseline[index]) * gains[index]));
            });
        });
        const transfers = new Map();
        for (let cycle = 0; cycle < form.repeat; cycle++) {
            for (const [index, key] of keys.entries()) {
                const time = rounded(form.start + cycle * duration + key.time * timeRatio);
                const matched = exactTimes.get(time) || original.find(key => Math.abs(key.time - time) <= 0.00001);
                const data = retimeKey(key, matched?.time ?? time, timeRatio, gains);
                if (matched) {
                    data.time = matched.time;
                    data.color = matched.color;
                }
                Timeline.time = time;
                Animator.resetLastValues();
                const pose = existing?.interpolate(channel, true) || [0, 0, 0];
                const delta = offsets[index];
                const pointCount = Math.max(delta.length, matched?.data_points.length || 0);
                data.data_points = Array.from({length: pointCount}, (_, point) => Object.fromEntries(axes.map((axis, i) => [axis,
                    matched ? matched.get(axis, point) : pose[i]])));
                transfers.set(matched || time, {data, matched,
                    offsets: Array.from({length: pointCount}, (_, point) => delta[Math.min(point, delta.length - 1)])});
            }
        }
        return [...transfers.values()];
    }

    function baseDialog(firstPerson) {
        const names = firstPerson ? firstPersonBaseNames()
            : ['walk', 'run', 'walk_right', 'walk_left', 'walk_back', 'idle_crouch', 'idle_crouch2', 'walk_crouch'];
        const tracks = firstPerson ? handsTracks : bodyTracks;
        const sampledTracks = Object.entries(tracks).filter(([name]) => firstPerson || !arms.includes(name));
        const current = Animation.selected;
        const form = {
            base: select('Base', names[0], options(names)),
            source: select('Origem', 'library', {library: 'Biblioteca Santoryu', project: 'Projeto atual, com biblioteca de reserva'}),
            mode: select('Composição', 'range', {range: 'Substituir no intervalo', replace: 'Substituir faixa inteira', add: 'Somar à pose existente'}),
            start: number('Início em segundos', Timeline.time, 0, 120, 0.01),
            duration: number('Duração de um ciclo em segundos (0 = original)', 0, 0, 120, 0.01),
            repeat: number('Número de ciclos', 1, 1, 24, 1),
            strength: number(firstPerson ? 'Intensidade em %' : 'Intensidade do corpo em %', 100, 0, 300, 1),
            ...(!firstPerson && {armStrength: number('Intensidade do movimento relativo dos braços em %', 100, 0, 300, 1)}),
            sample: {...number('Amostras por segundo', 30, 10, 60, 1), condition: f => (f.mode === 'add' || axes.some(axis => !f[axis]))
                && sampledTracks.some(([name, list]) => list.some(channel => f[`${name}_${channel}`]))},
            extend: check('Estender duração do clipe quando necessário'),
            ...Object.fromEntries(axes.map(axis => [axis, check(`Eixo ${axis.toUpperCase()}`)])),
        };
        for (const [name, list] of Object.entries(tracks)) {
            form[`map_${name}`] = {label: `Grupo para ${name}`, type: 'text', value: name};
            const relative = !firstPerson && arms.includes(name) ? ' (aditiva)' : '';
            for (const channel of list) form[`${name}_${channel}`] = check(`${name} · ${channel}${relative}`);
        }
        dialog({id: 'faa_base', title: `Copiar base ${firstPerson ? 'em primeira pessoa' : 'corporal'} → ${current.name}`,
            width: 560, form, onConfirm: form => safely(() => applyBase(form, current, tracks, firstPerson))});
    }

    function applyBase(form, dest, tracks, firstPerson) {
        if (!dest || !Animation.all.includes(dest)) throw new Error('Selecione uma animação existente como destino.');
        const source = getBase(form.base, form.source === 'project');
        const mapping = Object.fromEntries(Object.keys(tracks).map(name => [name, form[`map_${name}`] || name]));
        const groups = groupMap(mapping);
        const required = firstPerson ? arms : ['right_leg', 'left_leg', 'torso'];
        const missing = required.filter(name => !groups[name]);
        if (missing.length) throw new Error(`Grupos obrigatórios ausentes: ${missing.map(name => mapping[name]).join(', ')}.`);
        if (!axes.some(axis => form[axis])) throw new Error('Selecione pelo menos um eixo.');
        const duration = form.duration || source.length;
        const sourceLength = source.length || duration;
        if (duration <= 0) throw new Error('Informe a duração desta pose.');
        const timeRatio = duration / sourceLength;
        const end = form.start + duration * form.repeat;
        const inside = time => time >= form.start - 0.000001 && time <= end + 0.000001;
        if (end - form.start > 120) throw new Error('Use até 120 segundos por aplicação.');
        if (end > dest.length + 0.00001 && !form.extend) throw new Error('A base ultrapassa a duração do destino.');
        const partialAxes = axes.some(axis => !form[axis]);
        let scratch;
        const edits = [], absent = [];
        const previousTime = Timeline.time;
        try {
            for (const [name, list] of Object.entries(tracks)) {
                if (!groups[name]) { absent.push(mapping[name]); continue; }
                const existing = dest.animators[groups[name].uuid];
                const relativeArm = !firstPerson && arms.includes(name);
                const mode = form.mode;
                const gain = (relativeArm ? form.armStrength ?? 100 : form.strength) / 100;
                if (relativeArm && gain === 0) continue;
                for (const channel of list.filter(channel => form[`${name}_${channel}`])) {
                    const keys = keysOf(source, name, channel);
                    if (!keys.length) continue;
                    if (relativeArm) {
                        scratch ||= new Animation({name: 'preview', length: sourceLength, loop: source.loop, scope: dest.scope});
                        const reference = scratch.getBoneAnimator(groups[name]);
                        const transfers = copyRelativeArmKeys(form, reference, existing, channel, keys, duration, timeRatio, gain);
                        edits.push({group: groups[name], channel, transfers});
                        continue;
                    }
                    const defaultValue = neutral(channel);
                    const center = [defaultValue, defaultValue, defaultValue];
                    const old = existing?.[channel] || [];
                    const newKeys = new Map();
                    if (mode === 'add' || partialAxes) {
                        scratch ||= new Animation({name: 'preview', length: sourceLength, loop: source.loop, scope: dest.scope});
                        const ref = scratch.getBoneAnimator(groups[name]);
                        for (const key of keys) ref.addKeyframe(key);
                        const count = Math.ceil((end - form.start) * form.sample);
                        const gridTimes = Array.from({length: count + 1}, (_, index) => rounded(form.start + (end - form.start) * index / count));
                        const sourceTimes = [];
                        for (let cycle = 0; cycle < form.repeat; cycle++) {
                            for (const key of keys) sourceTimes.push(rounded(form.start + cycle * duration + key.time * timeRatio));
                        }
                        const times = new Set([...gridTimes, ...old.filter(key => inside(key.time)).map(key => key.time), ...sourceTimes]);
                        for (const time of times) {
                            const sourceTime = sampleSourceTime(time, form.start, end, duration, sourceLength);
                            Timeline.time = sourceTime;
                            Animator.resetLastValues();
                            const base = ref.interpolate(channel) || center;
                            const delta = base.map((value, index) => form[axes[index]] ? (value - defaultValue) * gain : 0);
                            Timeline.time = time;
                            Animator.resetLastValues();
                            const previous = existing?.interpolate(channel) || center;
                            const result = delta.map((value, index) => {
                                if (!form[axes[index]]) return previous[index];
                                if (mode !== 'add') return defaultValue + value;
                                return channel === 'scale' ? previous[index] * (1 + value) : previous[index] + value;
                            });
                            newKeys.set(time, frame(channel, time, result));
                        }
                    } else {
                        for (let cycle = 0; cycle < form.repeat; cycle++) {
                            for (const key of keys) {
                                const time = rounded(form.start + cycle * duration + key.time * timeRatio);
                                newKeys.set(time, scaleKey(key, time, timeRatio, [gain, gain, gain], center, center));
                            }
                        }
                    }
                    const keep = old.filter(key => (mode !== 'replace' || partialAxes) && !inside(key.time));
                    edits.push({group: groups[name], channel, keys: [...newKeys.values()], keep});
                }
            }
        } finally { Timeline.time = previousTime; }
        if (!edits.length) throw new Error('As faixas selecionadas não têm keyframes ou movimento aplicável.');
        commitAnimation(dest, end, edits, form.extend);
        toast(`${form.base} aplicada em ${edits.length} faixas.${absent.length ? ` Grupos opcionais ausentes: ${absent.join(', ')}.` : ''}`);
    }

    function commitAnimation(dest, end, edits, extend, label = copyAction) {
        const previousLength = dest.length;
        Undo.initEdit({animations: [dest]});
        try {
            for (const {group, channel, keys, keep, transfers} of edits) {
                const animator = dest.getBoneAnimator(group);
                if (!animator?.[channel]) throw new Error(`A faixa ${group.name} · ${channel} está indisponível neste clipe.`);
                if (transfers) {
                    for (const {data, matched, offsets = []} of transfers) {
                        const key = matched ? matched.extend(data) : animator.addKeyframe(data);
                        for (const [point, delta] of offsets.entries()) {
                            delta.forEach((value, axis) => { if (value !== 0) key.offset(axes[axis], value, point); });
                        }
                    }
                } else {
                    animator[channel].splice(0, animator[channel].length, ...keep);
                    for (const key of keys) animator.addKeyframe(key);
                }
                animator[channel].sort((a, b) => a.time - b.time);
            }
            if (extend && end > dest.length) dest.setLength(end);
        } catch (error) {
            Undo.cancelEdit(true);
            dest.setLength(previousLength);
            throw error;
        }
        dest.select();
        for (const group of new Set(edits.map(edit => edit.group))) dest.getBoneAnimator(group).addToTimeline(true);
        Undo.finishEdit(label, {animations: [dest]});
        Animator.preview();
    }

    function finishCopyHistory(entry, snapshot) {
        if (entry?.action === copyAction || entry?.action === adaptAction) {
            for (const [uuid, saved] of Object.entries(snapshot?.animations || {})) {
                const clip = Animation.all.find(animation => animation.uuid === uuid);
                // Blockbench restores length before removing the previous snapshot's keyframes.
                if (clip && clip.length !== saved.length) {
                    clip.setLength(saved.length);
                    if (Modes.animate && clip === Animation.selected) Animator.preview();
                }
            }
        }
        scheduleLive();
    }

    const undoCopy = ({entry}) => finishCopyHistory(entry, entry?.before);
    const redoCopy = ({entry}) => finishCopyHistory(entry, entry?.post);

    function armOf(cube) {
        const mapped = Project && previewArms.get(Project);
        for (let node = cube.parent; node instanceof Group; node = node.parent) {
            if (mapped ? mapped.has(node.uuid) : arms.includes(normalize(node.name))) return node;
        }
    }

    function headNode() {
        return Group.all.find(group => normalize(group.name) === 'head');
    }

    function cameraPose(rest, modelSpace) {
        const offset = new THREE.Vector3(settings.x, settings.y, settings.z);
        const angles = new THREE.Quaternion().setFromEuler(new THREE.Euler(
            -settings.pitch * Math.PI / 180, -settings.yaw * Math.PI / 180, settings.roll * Math.PI / 180, 'YXZ'));
        const point = rest.clone().add(offset);
        const head = headNode();
        if (settings.follow && head?.mesh) {
            const matrix = new THREE.Matrix4().multiplyMatrices(modelSpace, head.mesh.matrixWorld);
            const rotation = new THREE.Quaternion().setFromRotationMatrix(new THREE.Matrix4().extractRotation(matrix));
            point.lerp(offset.applyQuaternion(rotation).add(new THREE.Vector3().setFromMatrixPosition(matrix)), settings.follow / 100);
            angles.premultiply(new THREE.Quaternion().slerp(rotation, settings.follow / 100));
        }
        return {point, angles};
    }

    function enterCamera() {
        if (camera) return updateCamera();
        const preview = Preview.selected || Preview.main;
        if (!preview) throw new Error('Abra a área de visualização do modelo.');
        const old = preview.camPers;
        camera = {project: Project, preview, ortho: preview.isOrtho, angle: preview.angle,
            point: preview.camera.position.clone(), perspectivePoint: old.position.clone(), angles: old.quaternion.clone(),
            target: preview.controls.target.clone(), enabled: preview.controls.enabled, unlinked: preview.controls.unlinked,
            fov: old.fov, near: old.near, zoom: old.zoom, hidden: new Map()};
        preview.setProjectionMode(false);
        preview.controls.enabled = false;
        preview.controls.unlinked = true;
        updateCamera();
    }

    function restoreVisibility() {
        if (!camera) return;
        for (const [mesh, visible] of camera.hidden) mesh.visible = visible;
        camera.hidden.clear();
    }

    function updateCamera() {
        if (!camera) return;
        if (!valid() || Project !== camera.project) { leaveCamera(); return; }
        const {preview} = camera;
        restoreVisibility();
        if (settings.hands) for (const cube of Cube.all) {
            if (!armOf(cube) && cube.mesh) {
                camera.hidden.set(cube.mesh, cube.mesh.visible);
                cube.mesh.visible = false;
            }
        }
        const rest = new THREE.Vector3(...(headNode()?.origin || [0, 24, 0]));
        const model = Project.model_3d.matrixWorld;
        const {point, angles} = cameraPose(rest, model.clone().invert());
        const view = preview.camPers;
        view.position.copy(point.applyMatrix4(model));
        view.quaternion.copy(angles);
        view.near = 0.8;
        view.zoom = 1;
        preview.controls.target.copy(new THREE.Vector3(0, 0, -10).applyQuaternion(angles).add(view.position));
        preview.setFOV(settings.fov);
    }

    function leaveCamera() {
        if (!camera) return;
        const {preview, ortho, angle, point, perspectivePoint, angles, target, enabled, unlinked, fov, near, zoom} = camera;
        restoreVisibility();
        camera = null;
        preview.controls.target.copy(target);
        preview.setProjectionMode(ortho);
        preview.setLockedAngle(angle);
        preview.camera.position.copy(point);
        preview.camPers.position.copy(perspectivePoint);
        preview.camPers.quaternion.copy(angles);
        preview.camPers.near = near;
        preview.camPers.zoom = zoom;
        preview.setFOV(fov);
        preview.controls.enabled = enabled;
        preview.controls.unlinked = unlinked;
        preview.controls.update();
    }

    function cameraDialog() {
        dialog({id: 'faa_camera', title: 'Câmera em primeira pessoa', form: {
            x: number('Olho X (pixels do modelo)', settings.x, -32, 32, 0.1),
            y: number('Olho Y acima do pivô da cabeça', settings.y, -32, 32, 0.1),
            z: number('Olho Z (positivo recua)', settings.z, -32, 32, 0.1),
            yaw: number('Giro horizontal em graus', settings.yaw, -180, 180, 0.5),
            pitch: number('Inclinação vertical em graus', settings.pitch, -89, 89, 0.5),
            roll: number('Inclinação lateral em graus', settings.roll, -180, 180, 0.5),
            follow: number('Seguir a cabeça em %', settings.follow, 0, 100, 1),
            fov: number('Campo de visão vertical', settings.fov, 30, 110, 1),
            hands: check('Exibir somente braços e seus grupos filhos', settings.hands),
        }, onConfirm: form => safely(() => { settings = {...form}; enterCamera(); scheduleLive(); })});
    }

    function geometry(clips) {
        const ids = new Map(), objects = [], quads = [], textures = [], textureIds = new Map();
        function registerTexture(texture) {
            const key = texture?.uuid || '';
            if (!textureIds.has(key)) {
                let png = '';
                if (texture) {
                    const canvas = document.createElement('canvas');
                    canvas.width = texture.img.naturalWidth;
                    canvas.height = texture.img.naturalHeight;
                    if (!canvas.width || !canvas.height) throw new Error(`Textura indisponível: ${texture.name}.`);
                    if (canvas.width > 2048 || canvas.height > 2048) throw new Error(`Textura excede 2048 pixels: ${texture.name}.`);
                    canvas.getContext('2d').drawImage(texture.img, 0, 0);
                    png = canvas.toDataURL('image/png').split(',')[1];
                }
                textureIds.set(key, textures.push(png) - 1);
            }
            return textureIds.get(key);
        }
        Canvas.scene.updateMatrixWorld(true);
        for (const cube of Cube.all) {
            const mesh = cube.mesh;
            if (!cube.visibility || cube.export === false || !mesh?.geometry) continue;
            let hidden = false;
            for (let node = cube.parent; node instanceof Group; node = node.parent) if (!node.visibility) hidden = true;
            if (hidden) continue;
            // The selected model formats animate groups. Animated cubes, when supported, keep their own matrix.
            const animated = clips.some(clip => clip.animators[cube.uuid]?.keyframes.length);
            const object = animated || !mesh.parent ? mesh : mesh.parent;
            if (!ids.has(object)) ids.set(object, objects.push(object) - 1);
            const {position, uv, normal} = mesh.geometry.attributes;
            const arm = armOf(cube) ? 1 : 0;
            Canvas.face_order.forEach((name, face) => {
                if (cube.faces[name].texture === null) return;
                const texture = registerTexture(cube.faces[name].getTexture());
                const n = new THREE.Vector3().fromBufferAttribute(normal, face * 4);
                if (object !== mesh) n.transformDirection(mesh.matrix);
                const vertices = [0, 2, 3, 1].flatMap(corner => {
                    const index = face * 4 + corner;
                    const v = new THREE.Vector3().fromBufferAttribute(position, index);
                    if (object !== mesh) v.applyMatrix4(mesh.matrix);
                    return [...v.toArray(), uv.getX(index), 1 - uv.getY(index)].map(rounded);
                });
                quads.push([ids.get(object), texture, arm, ...n.toArray().map(rounded), ...vertices]);
            });
        }
        if (!quads.length) throw new Error('O modelo precisa de cubos visíveis e exportáveis.');
        if (quads.length > 15000 || objects.length > 256 || textures.length > 16) throw new Error('O modelo excede o limite da prévia.');
        return {objects, quads, textures};
    }

    function bake(form) {
        const animation = Animation.selected;
        if (!animation) throw new Error('Selecione um clipe na aba Animar.');
        const previousTime = Timeline.time;
        const modelInverse = () => Project.model_3d.matrixWorld.clone().invert();
        const rest = new THREE.Vector3(...(headNode()?.origin || [0, 24, 0]));
        const clips = form.stack ? Animation.all.filter(clip => clip.playing || clip === animation) : [animation];
        const length = animation.length;
        const count = Math.max(1, Math.ceil(length * form.rate));
        if (count > 3600) throw new Error('Reduza a duração ou a taxa para até 3600 amostras.');
        const {objects, quads, textures} = geometry(clips);
        if ((count + 1) * objects.length > 160000) throw new Error('Reduza a duração ou a taxa de captura.');
        const frames = [];
        const p = new THREE.Vector3(), q = new THREE.Quaternion(), s = new THREE.Vector3();
        try {
            for (let index = 0; index <= count; index++) {
                Timeline.time = length * index / count;
                Animator.showDefaultPose(true);
                Animator.stackAnimations(clips, false);
                const inverse = modelInverse();
                const {point, angles} = cameraPose(rest, inverse);
                const transforms = objects.flatMap(object => {
                    const matrix = new THREE.Matrix4().multiplyMatrices(inverse, object.matrixWorld);
                    matrix.decompose(p, q, s);
                    return [...p.toArray(), ...q.toArray(), ...s.toArray()].map(rounded);
                });
                const baseline = rest.clone().add(new THREE.Vector3(settings.x, settings.y, settings.z));
                frames.push([...point.toArray(), ...angles.toArray(), ...point.sub(baseline).toArray()].map(rounded).concat(transforms));
            }
        } finally { Timeline.time = previousTime; Animator.preview(); }
        return {name: animation.name, length, start: clamp(previousTime, 0, length), loop: form.loop === 'source' ? animation.loop : form.loop,
            view: form.view, playback: form.playback, speed: form.speed, fov: settings.fov, hands: settings.hands,
            worldCamera: form.worldCamera, quads, textures, frames};
    }

    function bridge(payload) {
        const path = require('node:path');
        const dir = path.join(SystemInfo.home_directory, '.fightingarts-animation-preview');
        const fs = bridgeFs ||= require('fs', {scope: dir, optional: true,
            message: 'Pasta local usada para enviar poses ao mod e receber a confirmação do Minecraft.'});
        if (!fs) throw new Error('Autorize a pasta local da prévia para enviar animações ao Minecraft.');
        fs.mkdirSync(dir, {recursive: true});
        const id = require('node:crypto').randomUUID();
        const temp = path.join(dir, `${id}.tmp`);
        const message = JSON.stringify({version: 1, id, sent: Date.now(), ...payload});
        if (Buffer.byteLength(message, 'utf8') > 20 * 1024 * 1024) throw new Error('A prévia excede 20 MB.');
        try {
            fs.writeFileSync(temp, message, {flag: 'wx'});
            fs.renameSync(temp, path.join(dir, 'request.json'));
        } finally { fs.rmSync(temp, {force: true}); }
        clearInterval(poll);
        const sent = Date.now();
        poll = setInterval(() => {
            try {
                const status = JSON.parse(fs.readFileSync(path.join(dir, 'status.json'), 'utf8'));
                if (status.id === id) { clearInterval(poll); toast(status.message); return; }
            } catch { /* Aguarda a confirmação do cliente. */ }
            if (Date.now() - sent > 15000) {
                clearInterval(poll);
                toast('Sem confirmação. Abra um mundo com o mod Animation Preview instalado.');
            }
        }, 300);
    }

    function scheduleLive() {
        if (!live) return;
        clearTimeout(pending);
        pending = setTimeout(() => {
            if (valid() && Project === live.project && Animation.selected) {
                safely(() => bridge({clip: bake({...live.form, view: 'current'})}));
            }
        }, 450);
    }

    function previewDialog() {
        dialog({id: 'faa_preview', title: 'Testar no Minecraft', form: {
            view: select('Perspectiva inicial', 'first', {first: 'Primeira pessoa', third: 'Terceira pessoa', current: 'Manter atual'}),
            playback: select('Reprodução', 'play', {play: 'Reproduzir desde o cursor', pause: 'Congelar no cursor'}),
            loop: select('Ao chegar ao fim', 'source', {source: 'Como no clipe', loop: 'Repetir', hold: 'Manter pose final', once: 'Encerrar prévia'}),
            speed: number('Velocidade', 1, 0.1, 4, 0.1),
            rate: select('Amostras por segundo', '30', options(['24', '30', '60'])),
            worldCamera: check('Aplicar o movimento da câmera também ao cenário', true),
            stack: check('Incluir clipes sobrepostos ativos na timeline'),
            live: check('Reenviar ao editar ou trocar de clipe', !!live),
        }, onConfirm: form => safely(() => {
            bridge({clip: bake(form)});
            live = form.live ? {project: Project, form} : null;
            if (form.view === 'first') enterCamera();
            toast('Prévia enviada ao Minecraft.');
        })});
    }

    function addAction(id, name, icon, condition, click) {
        const action = new Action(id, {name, icon, condition, click: () => safely(click)});
        actions.push(action);
    }

    function addMenuSection() {
        const existing = MenuBar.menus[menuId];
        const menu = existing || new BarMenu(menuId, [], {name: 'Fighting Arts'});
        menu.addAction({id: sectionId, name: 'Bases e prévias', icon: 'animation',
            children: [...actions.slice(0, -1), '_', actions.at(-1)]}, 0);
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
        Blockbench.showMessageBox({title: 'Bases e prévias', icon: 'help_outline', message: [
            '1. Abra um rig e entre em **Animate**. Selecione a animação que receberá os keyframes.',
            '2. No menu **Fighting Arts → Bases e prévias**, escolha **Copiar base corporal** ou **Copiar base em primeira pessoa**.',
            '3. Para converter o clipe selecionado usando uma referência do Santoryu, escolha **Adaptar para primeira pessoa**.',
            '4. Para revisar a pose, use **Alternar câmera em primeira pessoa**. Com o mod instalado e um mundo aberto, use **Testar no Minecraft…**.',
        ].join('\n')});
    }

    function stopPreview() {
        live = null;
        clearTimeout(pending);
        bridge({stop: true});
    }

    function changeMode() {
        if (camera && (!valid() || Project !== camera.project)) leaveCamera();
    }

    Plugin.register('fighting_arts_animation', {
        title: 'Fighting Arts Animation', author: 'Fighting Arts', icon: 'animation',
        description: 'Bases editáveis e prévia de animações do Blockbench no Minecraft.',
        version: '1.3.1', min_version: '5.2.0', variant: 'desktop',
        onload() {
            const selected = () => valid() && !!Animation.selected;
            addAction('faa_body', 'Copiar base corporal', 'directions_walk', selected, () => baseDialog(false));
            addAction('faa_hands', 'Copiar base em primeira pessoa', 'front_hand', selected, () => baseDialog(true));
            addAction('faa_adapt_fp', 'Adaptar para primeira pessoa', 'switch_camera', selected, adaptFirstPersonDialog);
            addAction('faa_camera_toggle', 'Alternar câmera em primeira pessoa', 'visibility', valid, () => camera ? leaveCamera() : enterCamera());
            addAction('faa_camera', 'Configurar câmera', 'videocam', valid, cameraDialog);
            addAction('faa_send', 'Testar no Minecraft…', 'play_arrow', selected, previewDialog);
            addAction('faa_stop', 'Parar teste no Minecraft', 'stop', () => true, stopPreview);
            addAction('faa_help', 'Como usar bases e prévias', 'help_outline', () => true, showHelp);
            addMenuSection();
            Blockbench.on('display_animation_frame', updateCamera);
            Blockbench.on('select_mode', changeMode);
            Blockbench.on('select_project', changeMode);
            Blockbench.on('finished_edit', scheduleLive);
            Blockbench.on('undo', undoCopy);
            Blockbench.on('redo', redoCopy);
            Blockbench.on('select_animation', scheduleLive);
        },
        onunload() {
            removeMenuSection();
            leaveCamera();
            live = null;
            clearTimeout(pending);
            clearInterval(poll);
            bridgeFs = null;
            for (const instance of dialogs) instance.hide().delete();
            dialogs.clear();
            for (const action of actions) action.delete();
            actions = [];
            for (const [event, handler] of Object.entries({display_animation_frame: updateCamera, select_mode: changeMode,
                select_project: changeMode, finished_edit: scheduleLive, undo: undoCopy, redo: redoCopy, select_animation: scheduleLive})) {
                Blockbench.removeListener(event, handler);
            }
        },
    });
})();
