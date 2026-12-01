import com.pixygaming.handcombat.animation.*;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * Runs the real animation engine outside Minecraft and prints the solved skeleton of sampled frames,
 * one line per frame, for render_preview.py.
 */
public class PosePreview {
	public static void main(String[] args) throws Exception {
		Path dir = Path.of(args[0]);
		int frames = Integer.parseInt(args[1]);
		for (int a = 2; a < args.length; a++) {
			String id = args[a];
			Animation animation;
			try (Reader reader = Files.newBufferedReader(dir.resolve(id + ".json"))) {
				animation = AnimationParser.parse(id, reader);
			}
			AnimationPlayer player = new AnimationPlayer();
			player.play(animation, 0, 1, 1);
			for (int f = 0; f < frames; f++) {
				float t = animation.length() * f / (frames - 1f);
				Pose pose = player.sample(t);
				PoseSolver.Skeleton s = PoseSolver.Skeleton.standing();
				StringBuilder out = new StringBuilder(id).append(' ').append(String.format(Locale.ROOT, "%.1f", t));
				BonePose root = null;
				if (pose != null) {
					PoseSolver.apply(pose, s);
					root = pose.get(Bone.ROOT);
				}
				for (PoseSolver.Part p : new PoseSolver.Part[]{s.head(), s.torso(), s.rightArm(), s.leftArm(),
						s.rightLeg(), s.leftLeg()}) {
					out.append(String.format(Locale.ROOT, " %f,%f,%f,%f,%f,%f", p.x, p.y, p.z, p.pitch, p.yaw, p.roll));
				}
				float w = root == null ? 0 : root.weight();
				out.append(String.format(Locale.ROOT, " %f,%f,%f,%f,%f,%f",
						root == null ? 0 : root.x() * w, root == null ? 0 : root.y() * w, root == null ? 0 : root.z() * w,
						root == null ? 0 : root.pitch() * w, root == null ? 0 : root.yaw() * w,
						root == null ? 0 : root.roll() * w));
				System.out.println(out);
			}
		}
	}
}
