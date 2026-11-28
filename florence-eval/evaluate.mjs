import { mkdir, readFile, readdir, writeFile } from 'node:fs/promises';
import { basename, extname, resolve } from 'node:path';
import { performance } from 'node:perf_hooks';
import sharp from 'sharp';
import { AutoProcessor, AutoTokenizer, env, Florence2ForConditionalGeneration, RawImage } from '@huggingface/transformers';

const modelId = 'onnx-community/Florence-2-base';
const task = '<OCR_WITH_REGION>';
const args = process.argv.slice(2);
const online = args.includes('--prepare');
const revision = 'd59e079711c57174f29265539fb4cc9f0f335916';
const dtype = {
  vision_encoder: args.includes('--fp32-vision') ? 'fp32' : args.includes('--uint8-vision') ? 'uint8' : 'int8',
  embed_tokens: 'int8',
  encoder_model: 'int8',
  decoder_model_merged: 'int8',
};
const input = args.find(arg => !arg.startsWith('--'));
env.cacheDir = resolve('.model-cache');
env.allowRemoteModels = online;
env.allowLocalModels = !online;

const started = performance.now();
const options = { revision, local_files_only: !online };
const processor = await AutoProcessor.from_pretrained(modelId, options);
const tokenizer = await AutoTokenizer.from_pretrained(modelId, options);
const model = await Florence2ForConditionalGeneration.from_pretrained(modelId, {
  ...options, device: 'cpu', dtype,
});
console.log('Model setup ms:', Math.round(performance.now() - started));
if (online) {
  await model.dispose();
  process.exit(0);
}

const files = input
  ? (await readdir(input)).filter(name => /\.(png|jpe?g|webp)$/i.test(name)).sort().map(name => resolve(input, name))
  : [null];
if (files.length === 0) throw new Error('Supply a folder with PNG, JPEG, or WebP photos.');
await mkdir('results', { recursive: true });
const prompt = tokenizer(processor.construct_prompts(task));

try {
  for (const [index, file] of files.entries()) {
    const pageStarted = performance.now();
    const png = file
      ? await sharp(await readFile(file), { limitInputPixels: 40_000_000 }).rotate().resize({
          width: 1800, height: 1800, fit: 'inside', withoutEnlargement: true,
        }).png().toBuffer()
      : await sharp(Buffer.from(`<svg xmlns="http://www.w3.org/2000/svg" width="900" height="1050">
          <rect width="900" height="1050" fill="white"/>
          <g font-family="sans-serif" font-size="42" fill="black">
            <text x="55" y="90">FICTIONAL PRACTICE FORM</text>
            <text x="55" y="175">Vehicle Permit Application</text>
            <text x="55" y="250">Form ID: SM-12</text>
            <text x="55" y="325">Revision: R03</text>
            <text x="55" y="460">Driving licence number</text>
          </g>
          <rect x="55" y="485" width="650" height="75" fill="none" stroke="black" stroke-width="3"/>
        </svg>`)).png().toBuffer();
    const image = await RawImage.fromBlob(new Blob([png], { type: 'image/png' }));
    const vision = await processor(image);
    const inferenceStarted = performance.now();
    const ids = await model.generate({ ...prompt, ...vision, max_new_tokens: 512, num_beams: 1, do_sample: false });
    const inferenceMs = performance.now() - inferenceStarted;
    const raw = tokenizer.batch_decode(ids, { skip_special_tokens: false })[0];
    const regions = processor.post_process_generation(raw, task, image.size)[task];
    if (!Array.isArray(regions?.quad_boxes) || !Array.isArray(regions?.labels)) {
      throw new Error(`Unexpected OCR response for ${file ?? 'synthetic sample'}`);
    }
    const polygons = regions.quad_boxes.filter(box => box.length === 8 && box.every(Number.isFinite))
      .map(box => '<polygon points="' + box.join(' ') + '" fill="none" stroke="#ff5722" stroke-width="3"/>')
      .join('');
    const [width, height] = image.size;
    const name = file ? basename(file, extname(file)).replace(/[^\p{L}\p{N}._-]/gu, '_') : 'synthetic-en';
    const output = resolve('results', `${String(index + 1).padStart(3, '0')}-${name}`);
    const report = {
      modelId, revision, task, device: 'cpu', dtype, input: file ? basename(file) : 'synthetic-en',
      imageSize: image.size, inferenceMs: Math.round(inferenceMs), pageMs: Math.round(performance.now() - pageStarted),
      generatedTokenCount: ids.dims.at(-1), maxNewTokens: 512, regions,
    };
    if (!file) report.expectedAnchors = ['Vehicle Permit Application', 'SM-12', 'R03', 'Driving licence number'];
    await writeFile(output + '.json', JSON.stringify(report, null, 2) + '\n');
    await writeFile(output + '.svg', `<svg xmlns="http://www.w3.org/2000/svg" width="${width}" height="${height}" viewBox="0 0 ${width} ${height}"><image href="data:image/png;base64,${png.toString('base64')}" width="${width}" height="${height}"/>${polygons}</svg>`);
    console.log(JSON.stringify({ input: report.input, regions: regions.labels.length, pageMs: report.pageMs, output }));
  }
} finally {
  await model.dispose();
}
