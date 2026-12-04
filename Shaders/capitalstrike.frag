uniform float charge;
uniform float angle;

const float PI = 3.1416;
const float texSize = 128.0;
const float crysTop = (59.0-2.0)/texSize;
const float crysBottom = (96.0+2.0)/texSize;
const float crysLeft = 1.0/texSize;
const float crysRight = 22.0/texSize;

void main() {
	vec2 texUV = texcoord;

    // Mask to the crystal region in UV space (use step/smoothstep instead of clamping wave phase)
    float inX = step(crysLeft, texUV.x) * (1.0 - step(crysRight, texUV.x));
    float minY = min(crysTop, crysBottom);
    float maxY = max(crysTop, crysBottom);
    float inY = step(minY, texUV.y) * (1.0 - step(maxY, texUV.y));
    float mask = inX * inY;

    // Normalized position (0.0 to 1.0) across the crystal height
    float yNorm = (texUV.y - crysTop) / (crysBottom - crysTop);

    // Rate scales with charge; wave travels along yNorm
    float speed = mix(1.0, 12.0, charge);
    float waves = 3.0;
    float rawWave = sin(yNorm * PI * 2.0 * waves + angle*0.0125);

    // Positive brightness crest in [0.0, 1.0], scaled by charge and region mask
    float crest = max(0.0, rawWave);
    float strength = crest * charge * mask;

    vec4 orig = texture2D(bgl_RenderedTexture, texUV);
	vec4 dark = orig*0.33;
	dark.b = max(dark.b, 0.8);
	dark.g = max(dark.g, 0.5);
    vec4 waveColor = vec4(
        min(1.0, orig.r * 1.1),
        min(1.0, orig.g * 1.25),
        1.0,
        orig.a
    );

    gl_FragColor = mix(mix(orig, dark, charge), waveColor, 1.0-strength);
}