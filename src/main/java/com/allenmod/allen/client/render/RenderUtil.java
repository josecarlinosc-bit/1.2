package com.allenmod.allen.client.render;

import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Desenho manual de quads/caixas/tubos em "pixels" de modelo (1/16 de bloco). Cores sólidas, sem textura. */
final class RenderUtil {
	static final float S = 1f / 16f;

	private RenderUtil() {}

	static void vert(MatrixStack.Entry e, VertexConsumer vc, float x, float y, float z, int c, int light, int overlay,
			float nx, float ny, float nz) {
		Matrix4f m = e.getPositionMatrix();
		vc.vertex(m, x * S, y * S, z * S)
				.color((c >> 16) & 255, (c >> 8) & 255, c & 255, (c >>> 24) & 255)
				.texture(0.5f, 0.5f)
				.overlay(overlay)
				.light(light)
				.normal(e, nx, ny, nz);
	}

	static void quad(MatrixStack.Entry e, VertexConsumer vc, Vector3f a, Vector3f b, Vector3f c, Vector3f d, int color,
			int light, int overlay, float nx, float ny, float nz) {
		vert(e, vc, a.x, a.y, a.z, color, light, overlay, nx, ny, nz);
		vert(e, vc, b.x, b.y, b.z, color, light, overlay, nx, ny, nz);
		vert(e, vc, c.x, c.y, c.z, color, light, overlay, nx, ny, nz);
		vert(e, vc, d.x, d.y, d.z, color, light, overlay, nx, ny, nz);
	}

	/** Retângulo no plano da frente do rosto (normal -Z). */
	static void rect(MatrixStack.Entry e, VertexConsumer vc, float x0, float y0, float x1, float y1, float z, int color,
			int light, int overlay) {
		vert(e, vc, x0, y0, z, color, light, overlay, 0, 0, -1);
		vert(e, vc, x0, y1, z, color, light, overlay, 0, 0, -1);
		vert(e, vc, x1, y1, z, color, light, overlay, 0, 0, -1);
		vert(e, vc, x1, y0, z, color, light, overlay, 0, 0, -1);
	}

	/** Triângulo (quad degenerado) no plano da frente. */
	static void tri(MatrixStack.Entry e, VertexConsumer vc, float x0, float y0, float x1, float y1, float x2, float y2,
			float z, int color, int light, int overlay) {
		vert(e, vc, x0, y0, z, color, light, overlay, 0, 0, -1);
		vert(e, vc, x1, y1, z, color, light, overlay, 0, 0, -1);
		vert(e, vc, x2, y2, z, color, light, overlay, 0, 0, -1);
		vert(e, vc, x2, y2, z, color, light, overlay, 0, 0, -1);
	}

	/** Linha grossa no plano da frente, de (x0,y0) a (x1,y1). */
	static void line(MatrixStack.Entry e, VertexConsumer vc, float x0, float y0, float x1, float y1, float thick, float z,
			int color, int light, int overlay) {
		float dx = x1 - x0, dy = y1 - y0;
		float len = (float) Math.sqrt(dx * dx + dy * dy);
		if (len < 1e-4f) return;
		float nx = -dy / len * thick * 0.5f, ny = dx / len * thick * 0.5f;
		vert(e, vc, x0 + nx, y0 + ny, z, color, light, overlay, 0, 0, -1);
		vert(e, vc, x0 - nx, y0 - ny, z, color, light, overlay, 0, 0, -1);
		vert(e, vc, x1 - nx, y1 - ny, z, color, light, overlay, 0, 0, -1);
		vert(e, vc, x1 + nx, y1 + ny, z, color, light, overlay, 0, 0, -1);
	}

	/** Caixa alinhada aos eixos, uma cor só. */
	static void box(MatrixStack.Entry e, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1,
			int color, int light, int overlay) {
		// frente (-z) e trás (+z)
		face(e, vc, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, color, light, overlay, 0, 0, -1);
		face(e, vc, x0, y0, z1, x0, y1, z1, x1, y1, z1, x1, y0, z1, color, light, overlay, 0, 0, 1);
		// lados
		face(e, vc, x0, y0, z0, x0, y1, z0, x0, y1, z1, x0, y0, z1, color, light, overlay, -1, 0, 0);
		face(e, vc, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, color, light, overlay, 1, 0, 0);
		// topo (y menor = em cima no espaço do modelo) e fundo
		face(e, vc, x0, y0, z0, x0, y0, z1, x1, y0, z1, x1, y0, z0, color, light, overlay, 0, -1, 0);
		face(e, vc, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, color, light, overlay, 0, 1, 0);
	}

	private static void face(MatrixStack.Entry e, VertexConsumer vc, float ax, float ay, float az, float bx, float by, float bz,
			float cx, float cy, float cz, float dx, float dy, float dz, int color, int light, int overlay,
			float nx, float ny, float nz) {
		vert(e, vc, ax, ay, az, color, light, overlay, nx, ny, nz);
		vert(e, vc, bx, by, bz, color, light, overlay, nx, ny, nz);
		vert(e, vc, cx, cy, cz, color, light, overlay, nx, ny, nz);
		vert(e, vc, dx, dy, dz, color, light, overlay, nx, ny, nz);
	}

	/** Tubo quadrado de p0 a p1 (larguras w0 -> w1). */
	static void tube(MatrixStack.Entry e, VertexConsumer vc, Vector3f p0, Vector3f p1, float w0, float w1, int color,
			int light, int overlay) {
		Vector3f d = new Vector3f(p1).sub(p0);
		if (d.lengthSquared() < 1e-6f) return;
		d.normalize();
		Vector3f ref = Math.abs(d.y) > 0.9f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
		Vector3f u = new Vector3f(d).cross(ref).normalize();
		Vector3f v = new Vector3f(d).cross(u).normalize();
		Vector3f[] a = corners(p0, u, v, w0 * 0.5f);
		Vector3f[] b = corners(p1, u, v, w1 * 0.5f);
		for (int i = 0; i < 4; i++) {
			int j = (i + 1) % 4;
			Vector3f n = new Vector3f(a[i]).add(a[j]).sub(p0).sub(p0).normalize().mul(1f);
			quad(e, vc, a[i], a[j], b[j], b[i], color, light, overlay, n.x, n.y, n.z);
		}
		quad(e, vc, b[0], b[1], b[2], b[3], color, light, overlay, d.x, d.y, d.z);
	}

	private static Vector3f[] corners(Vector3f c, Vector3f u, Vector3f v, float h) {
		return new Vector3f[] {
				new Vector3f(c).fma(h, u).fma(h, v),
				new Vector3f(c).fma(-h, u).fma(h, v),
				new Vector3f(c).fma(-h, u).fma(-h, v),
				new Vector3f(c).fma(h, u).fma(-h, v)
		};
	}

	/** Cor por quad de um elipsoide a partir da normal (espaço do modelo: y para baixo). Retorna 0 para não desenhar. */
	interface ColorFn { int color(float nx, float ny, float nz); }

	/**
	 * Elipsoide (esfera achatada) feito de quads com normais suaves. rz>0: a "frente" (phi=0) aponta para -z;
	 * rz<0: aponta para +z (costas). Dá o formato REDONDO do busto e da bunda.
	 */
	static void ellipsoid(MatrixStack.Entry e, VertexConsumer vc, float cx, float cy, float cz, float rx, float ry, float rz,
			int lon, int lat, int light, int overlay, ColorFn fn) {
		for (int i = 0; i < lat; i++) {
			double t0 = -Math.PI / 2 + Math.PI * i / lat, t1 = -Math.PI / 2 + Math.PI * (i + 1) / lat;
			for (int j = 0; j < lon; j++) {
				double p0 = 2 * Math.PI * j / lon, p1 = 2 * Math.PI * (j + 1) / lon;
				float[] n = ellNormal(rx, ry, rz, (t0 + t1) * 0.5, (p0 + p1) * 0.5);
				int c = fn.color(n[0], n[1], n[2]);
				if (c == 0) continue;
				double[][] ts = {{t0, p0}, {t0, p1}, {t1, p1}, {t1, p0}};
				for (double[] q : ts) {
					double ct = Math.cos(q[0]);
					float x = cx + (float) (rx * ct * Math.sin(q[1]));
					float y = cy - (float) (ry * Math.sin(q[0]));
					float z = cz - (float) (rz * ct * Math.cos(q[1]));
					float[] vn = ellNormal(rx, ry, rz, q[0], q[1]);
					vert(e, vc, x, y, z, c, light, overlay, vn[0], vn[1], vn[2]);
				}
			}
		}
	}

	/** Igual a {@link #ellipsoid}, mas texturizado por projeção planar vista de trás (u pelo x do corpo, v pelo y). */
	static void ellipsoidTex(MatrixStack.Entry e, VertexConsumer vc, float ux, float uy, float rx, float ry, float rz,
			int lon, int lat, int light, int overlay) {
		Matrix4f m = e.getPositionMatrix();
		for (int i = 0; i < lat; i++) {
			double t0 = -Math.PI / 2 + Math.PI * i / lat, t1 = -Math.PI / 2 + Math.PI * (i + 1) / lat;
			for (int j = 0; j < lon; j++) {
				double p0 = 2 * Math.PI * j / lon, p1 = 2 * Math.PI * (j + 1) / lon;
				double[][] ts = {{t0, p0}, {t0, p1}, {t1, p1}, {t1, p0}};
				for (double[] q : ts) {
					double ct = Math.cos(q[0]);
					float x = (float) (rx * ct * Math.sin(q[1]));
					float y = -(float) (ry * Math.sin(q[0]));
					float z = -(float) (rz * ct * Math.cos(q[1]));
					float[] vn = ellNormal(rx, ry, rz, q[0], q[1]);
					float u = Math.max(0f, Math.min(1f, (ux + x + 5f) / 10f));
					float v = Math.max(0f, Math.min(1f, (uy + y - 5f) / 10f));
					vc.vertex(m, x * S, y * S, z * S).color(255, 255, 255, 255).texture(u, v)
							.overlay(overlay).light(light).normal(e, vn[0], vn[1], vn[2]);
				}
			}
		}
	}

	private static float[] ellNormal(float rx, float ry, float rz, double t, double p) {
		double ct = Math.cos(t);
		double nx = ct * Math.sin(p) / rx, ny = -Math.sin(t) / ry, nz = -ct * Math.cos(p) / rz;
		double l = Math.sqrt(nx * nx + ny * ny + nz * nz);
		if (l < 1e-6) return new float[] {0, 0, -1};
		return new float[] {(float) (nx / l), (float) (ny / l), (float) (nz / l)};
	}

	/** z da superfície de um elipsoide de costas (rz>0 aqui = raio) na posição (x,y); NaN se fora. */
	static float backSurfaceZ(float x, float y, float cx, float cy, float cz, float rx, float ry, float rz) {
		float a = (x - cx) / rx, b = (y - cy) / ry;
		float k = 1f - a * a - b * b;
		if (k <= 0f) return Float.NaN;
		return cz + rz * (float) Math.sqrt(k);
	}

	/** Estrela arredondada (flor de 5 lobos) colada na superfície, apontando pra cima. */
	static void roundStar(MatrixStack.Entry e, VertexConsumer vc, float sx, float sy, float radius, int color, int light,
			int overlay, float[][] cheeks) {
		final int seg = 48, rings = 3;
		for (int r = 0; r < rings; r++) {
			float r0 = radius * r / rings, r1 = radius * (r + 1) / rings;
			for (int i = 0; i < seg; i++) {
				double a0 = 2 * Math.PI * i / seg, a1 = 2 * Math.PI * (i + 1) / seg;
				double[][] pts = {{r0, a0}, {r0, a1}, {r1, a1}, {r1, a0}};
				for (double[] q : pts) {
					double a = q[1];
					double rad = q[0] * (1.0 + 0.42 * Math.cos(5 * (a - Math.PI / 2)));
					float x = sx + (float) (rad * Math.cos(a));
					float y = sy - (float) (rad * Math.sin(a));
					float z = -999f;
					for (float[] c : cheeks) {
						float zz = backSurfaceZ(x, y, c[0], c[1], c[2], c[3], c[4], c[5]);
						if (!Float.isNaN(zz) && zz > z) z = zz;
					}
					if (z < -900f) z = 2.2f;
					vert(e, vc, x, y, z + 0.04f, color, light, overlay, 0, 0, 1);
				}
			}
		}
	}

	static int argb(int a, int r, int g, int b) {
		return (a << 24) | (r << 16) | (g << 8) | b;
	}
}
