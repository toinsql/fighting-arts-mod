const { execFileSync } = require('node:child_process');
const fs = require('node:fs');
const path = require('node:path');

const root = path.resolve(__dirname, '../..');
const properties = fs.readFileSync(path.join(root, 'gradle.properties'), 'utf8');
const version = properties.match(/^mod_version=(.+)$/m)[1].trim();
const jar = path.join(root, 'build/libs', 'fighting-arts-' + version + '.jar');
const entries = execFileSync('jar', ['tf', jar], { encoding: 'utf8' }).split(/\r?\n/);
const fixtures = fs.readdirSync(__dirname).filter(file => file.endsWith('.java')).map(file => file.slice(0, -5));
const leaked = entries.filter(entry => entry.startsWith('fightingarts/DebugCommands') || fixtures.includes(path.basename(entry).split(/[.$]/)[0]));
if (leaked.length) throw new Error('Fixture no JAR: ' + leaked.join(', '));
const skills = execFileSync('javap', ['-p', '-classpath', jar, 'fightingarts.SantoryuSkills'], { encoding: 'utf8' });
if (skills.includes('registerDebugCommand')) throw new Error('Registro do comando de fixture no JAR');
console.log('PASS JAR sem classes de fixture e sem o registro do comando de teste');
