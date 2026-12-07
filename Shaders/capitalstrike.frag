#import color
#import noise

uniform float charge;
uniform float angle;
uniform int phase;
uniform float lightingFactor;
uniform float corruption;

varying vec4 vLightMapColor;

const float PI = 3.1416;
const float texSize = 128.0;
const float crysTop = (59.0-2.0)/texSize;
const float crysBottom = (96.0+2.0)/texSize;
const float crysLeft = 1.0/texSize;
const float crysRight = 22.0/texSize;

void main() {
	vec2 texUV = texcoord;
    vec4 orig = texture2D(bgl_RenderedTexture, texUV);
	vec4 color = orig;
	float lightIntensity = lightingFactor;

	if (phase == 0) {
		vec3 hsb = rgb2hsb(color.rgb);
		//float dHue = hsb.x-0.133;
		//float hueFac = 1.0-dHue*5.0;
		float hueFac = hsb.y;
		lightIntensity = max(0.0, 1.0-(hueFac*2.0*charge));
	}
	if (phase == 1) {
		vec3 hsb = rgb2hsb(color.rgb);
		//float dHue = hsb.x;
		//float hueFac = 1.0-dHue*5.0;
		float hueFac = hsb.y;
		lightIntensity = max(0.0, 1.0-(hueFac*charge));
		color.r = min(1.0, color.r*(1.0+0.5*charge*hueFac));
	}
	else if (phase == 2) {
		lightIntensity = 0.0;
		float inX = step(crysLeft, texUV.x) * (1.0 - step(crysRight, texUV.x));
		float minY = min(crysTop, crysBottom);
		float maxY = max(crysTop, crysBottom);
		float inY = step(minY, texUV.y) * (1.0 - step(maxY, texUV.y));
		float mask = inX * inY;

		float yNorm = (texUV.y - crysTop) / (crysBottom - crysTop);

		float waves = 4.0;
		float rawWave = sin(yNorm * PI * 2.0 * waves + angle*0.01875);

		float crest = max(0.0, (rawWave-0.5)*2.0);
		float strength = crest * charge * mask * (1.0 - corruption);

		vec4 waveColor = vec4(min(1.0, orig.r * 1.4), min(1.0, orig.g * 1.75), 1.0, orig.a);
		strength = max(strength, (0.5+0.5*sin(time * PI * 2.0 * 0.2))*max(0.0, (charge-0.5)*2.0));
		vec3 corrupted = rgb2hsb(orig.rgb);
		corrupted.x = 0.205;
		corrupted.y = min(1.0, corrupted.y*3.0);
		corrupted.z = min(max(0.0, corrupted.z-0.8)*5.5, 1.0);
		corrupted = hsb2rgb(corrupted);
		vec4 baseColor = vec4(mix(orig.rgb, corrupted, corruption), orig.a);
		color = mix(baseColor, waveColor, strength);
		
		if (corruption > 0.0) {
			float noiseVal = snoise3d(vec3(texUV*18.0, time*0.012));
			vec3 dark = rgb2hsb(color.rgb);
			dark.y = 0.0;
			dark.z = dark.z*0.05;
			dark = hsb2rgb(dark);
			color = mix(color, vec4(dark, color.a), 1.0 - step(mix(0.0, 0.33, corruption), abs(noiseVal)));
		}
	}
	if (corruption > 0.0) {
		lightIntensity = mix(lightIntensity, 1.0, corruption);
	}

    gl_FragColor = color * gl_Color * mix(vec4(1.0, 1.0, 1.0, 1.0), vLightMapColor, lightIntensity);
}