#import color
#import effects
#import math

float random2D(vec2 st) {
	return fract(sin(dot(st, vec2(12.9898, 78.233))) * 43758.5453123);
}

vec3 extractBright(vec3 color, float threshold, float knee) {
	float peak = max(color.r, max(color.g, color.b));
	float luma = getVisualBrightness(color);
	float score = mix(peak, luma, 0.20);

	float soft = score - threshold + knee;
	soft = clamp(soft, 0.0, 2.0 * knee);
	soft = (soft * soft) / (4.0 * knee + 0.00001);

	float amount = max(soft, score - threshold);
	float denom = max(score, 0.00001);

	return color * (amount / denom);
}

void main() {
	vec4 orig = texture2D(bgl_RenderedTexture, texcoord);
	float aspect = float(screenWidth) / max(float(screenHeight), 1.0);
	vec2 texel = vec2(1.0 / max(float(screenWidth), 1.0), 1.0 / max(float(screenHeight), 1.0));

	float threshold = 0.50;
	float knee = 0.25;

	float angle = random2D(texcoord * vec2(float(screenWidth), float(screenHeight))) * 6.2831853;
	float ca = cos(angle);
	float sa = sin(angle);
	mat2 rot = mat2(ca, sa, -sa, ca);

	// Smaller 11x11 loop (HALF = 5) to stay safely under driver unroll/linker limits
	const int HALF = 5;
	const float MAX_R = float(HALF);
	float maxRadiusUV = 0.115;

	vec3 glowAcc = vec3(0.0);
	float wSum = 0.0;

	for (int y = -HALF; y <= HALF; y++) {
		for (int x = -HALF; x <= HALF; x++) {
			vec2 p = vec2(float(x), float(y)) / MAX_R;
			float dist = length(p);
			if (dist > 1.0) continue;

			float stretchedDist = pow(dist, 1.35) * maxRadiusUV;
			vec2 dir = (dist > 0.0001) ? (rot * (p / dist)) : vec2(0.0);
			vec2 offset = vec2(dir.x / aspect, dir.y) * stretchedDist;
			vec2 uv = clamp(texcoord + offset, texel * 0.5, 1.0 - texel * 0.5);

			float w = exp(-11.0 * dist * dist) * 1.5 + exp(-2.0 * dist * dist) * 1.0;

			vec3 col = texture2D(bgl_RenderedTexture, uv).rgb;
			glowAcc += extractBright(col, threshold, knee) * w;
			wSum += w;
		}
	}

	vec3 avgGlow = glowAcc / max(wSum, 0.00001);

	vec3 combined = avgGlow * (3.4 * max(intensity, 0.0));
	vec3 softGlow = combined / (1.0 + combined * 1.15);

	gl_FragColor = vec4(orig.rgb + softGlow, orig.a);
}