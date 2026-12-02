const assert = require('assert');
const fs = require('fs');
const vm = require('vm');
const context = { console };
context.window = context;
vm.createContext(context);
for (const file of [
  'overstone/course-package.js',
  'overstone/course-model.js',
  'overstone/hole-detection.js'
]) vm.runInContext(fs.readFileSync(file, 'utf8'), context, { filename: file });
const html = fs.readFileSync('overstone/index.html', 'utf8');
const scriptBlocks = html.split('<script').slice(1).map(block => {
  const start = block.indexOf('>') + 1;
  const end = block.indexOf('</script>');
  return end >= start ? block.slice(start, end) : '';
}).filter(Boolean);
scriptBlocks.forEach((script, index) => new vm.Script(script, { filename: 'inline-script-' + index }));
assert(!/UIDO_OVERSTONE|HOLE_META|course-source-model\.js|course-layer\.js/.test(html),
  'shared screen still contains course-specific source references');
const pkg = context.KITE_COURSE_PACKAGE;
const nativePkg = JSON.parse(fs.readFileSync('overstone/course-package.json', 'utf8'));
assert.strictEqual(JSON.stringify(nativePkg), JSON.stringify(pkg), 'native and web course package representations must match');
assert(html.includes('KiteAndroid.updateYardages'), 'page must refresh background yardage snapshot');
assert(html.includes('KiteAndroid.speakYardages'), 'page must retain spoken yardage action');
assert.strictEqual(pkg.schemaVersion, 1);
assert.strictEqual(pkg.holes.length, 18);
assert.strictEqual(context.KITE_COURSE.name, pkg.courseName);
assert.strictEqual(Object.keys(context.KITE_COURSE_HOLES).length, 18);
for (const hole of pkg.holes) {
  assert(hole.centreline.length >= 2, 'hole centreline missing');
  assert(hole.green && hole.green.front && hole.green.middle && hole.green.back,
    'Overstone green F/M/B data missing for hole ' + hole.holeNumber);
}
const detector = new context.KiteHoleDetector(pkg);
const h1 = pkg.holes[0];
const midpoint = h1.centreline[Math.floor(h1.centreline.length / 2)];
detector.reset(null);
for (let i = 0; i < 3; i++) {
  const result = detector.update(midpoint, 5);
  assert.notStrictEqual(result.reason, 'confirmed');
}
const confirmed = detector.update(midpoint, 5);
assert.strictEqual(confirmed.reason, 'confirmed');
assert.strictEqual(confirmed.holeNumber, h1.holeNumber);
const lowAccuracy = detector.update(midpoint, 40);
assert.strictEqual(lowAccuracy.reason, 'low-accuracy');
console.log('Kite course package tests passed: page syntax, neutral references, schema, 18-hole dataset, green F/M/B, detector confirmation and accuracy gate.');
