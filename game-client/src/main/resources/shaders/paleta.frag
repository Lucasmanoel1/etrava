// Sprites indexados (D-103): a textura guarda, no alfa, o índice da cor na paleta (1 byte por
// pixel em vez de 4); a cor sai da textura da paleta (256×1). Na vista de longe (u_reduz), a
// média de 2×2 é feita já em cor — o filtro linear da textura misturaria índices.
// u_silhueta: modo máscara (como silhouette.frag), cor do vértice e só a cobertura da paleta.
#ifdef GL_ES
precision mediump float;
#endif
varying vec4 v_color;
varying vec2 v_texCoords;
uniform sampler2D u_texture;   // página 0 do atlas indexado (a que o lote liga)
// V8: as outras páginas, ligadas nas unidades 2 a 12. A parte inteira de u diz a página; assim
// sprites de páginas diferentes saem no mesmo lote (a ordem de profundidade intercala todas).
uniform sampler2D u_pag1;
uniform sampler2D u_pag2;
uniform sampler2D u_pag3;
uniform sampler2D u_pag4;
uniform sampler2D u_pag5;
uniform sampler2D u_pag6;
uniform sampler2D u_pag7;
uniform sampler2D u_pag8;
uniform sampler2D u_pag9;
uniform sampler2D u_pag10;
uniform sampler2D u_pag11;
uniform sampler2D u_paleta;
uniform vec2 u_texel;
uniform float u_reduz;
uniform float u_silhueta;

float indice(vec2 uv, float pag) {
    if (pag < 0.5) return texture2D(u_texture, uv).a;
    if (pag < 1.5) return texture2D(u_pag1, uv).a;
    if (pag < 2.5) return texture2D(u_pag2, uv).a;
    if (pag < 3.5) return texture2D(u_pag3, uv).a;
    if (pag < 4.5) return texture2D(u_pag4, uv).a;
    if (pag < 5.5) return texture2D(u_pag5, uv).a;
    if (pag < 6.5) return texture2D(u_pag6, uv).a;
    if (pag < 7.5) return texture2D(u_pag7, uv).a;
    if (pag < 8.5) return texture2D(u_pag8, uv).a;
    if (pag < 9.5) return texture2D(u_pag9, uv).a;
    if (pag < 10.5) return texture2D(u_pag10, uv).a;
    return texture2D(u_pag11, uv).a;
}

vec4 cor(vec2 uv) {
    float pag = floor(uv.x);
    float i = indice(vec2(uv.x - pag, uv.y), pag);
    return texture2D(u_paleta, vec2((i * 255.0 + 0.5) / 256.0, 0.5));
}

void main() {
    vec4 c;
    if (u_reduz > 0.5) {
        vec2 d = u_texel * 0.5;
        c = (cor(v_texCoords + vec2(-d.x, -d.y)) + cor(v_texCoords + vec2(d.x, -d.y))
           + cor(v_texCoords + vec2(-d.x, d.y)) + cor(v_texCoords + d)) * 0.25;
    } else {
        c = cor(v_texCoords);
    }
    if (u_silhueta > 0.5) {
        float a = c.a * v_color.a;
        gl_FragColor = vec4(v_color.rgb * a, a);
    } else {
        gl_FragColor = v_color * c;
    }
}
