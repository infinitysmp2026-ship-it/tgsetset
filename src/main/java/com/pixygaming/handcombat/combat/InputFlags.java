package com.pixygaming.handcombat.combat;

/** Movement keys held when an action was requested, packed into one byte for the network. */
public record InputFlags(boolean forward, boolean back, boolean left, boolean right, boolean sneak, boolean sprint) {
	public static final InputFlags NONE = new InputFlags(false, false, false, false, false, false);

	public int pack() {
		int bits = 0;
		if (forward) bits |= 1;
		if (back) bits |= 2;
		if (left) bits |= 4;
		if (right) bits |= 8;
		if (sneak) bits |= 16;
		if (sprint) bits |= 32;
		return bits;
	}

	public static InputFlags unpack(int bits) {
		return new InputFlags((bits & 1) != 0, (bits & 2) != 0, (bits & 4) != 0, (bits & 8) != 0,
				(bits & 16) != 0, (bits & 32) != 0);
	}

	/** True when strafing in exactly one direction. */
	public boolean strafing() {
		return left != right;
	}

	public boolean backward() {
		return back && !forward;
	}
}
