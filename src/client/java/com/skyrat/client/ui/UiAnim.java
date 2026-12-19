package com.skyrat.client.ui;

/** Time-based animation with the same forward/backward semantics as Sigma's Animation. */
public final class UiAnim {
	public enum Direction {
		FORWARDS, BACKWARDS
	}

	private int duration;
	private int reverseDuration;
	private Direction direction;
	private long startTime;
	private long reverseStartTime;

	public UiAnim(int duration, int reverseDuration) {
		this(duration, reverseDuration, Direction.FORWARDS);
	}

	public UiAnim(int duration, int reverseDuration, Direction initialDirection) {
		this.duration = Math.max(1, duration);
		this.reverseDuration = Math.max(1, reverseDuration);
		this.direction = Direction.FORWARDS;
		long now = System.currentTimeMillis();
		this.startTime = now;
		this.reverseStartTime = now;
		this.changeDirection(initialDirection);
	}

	public void changeDirection(Direction newDirection) {
		if (this.direction == newDirection) {
			return;
		}
		long now = System.currentTimeMillis();
		if (newDirection == Direction.FORWARDS) {
			this.startTime = now - (long) (this.calcPercent() * this.duration);
		} else {
			this.reverseStartTime = now - (long) ((1.0F - this.calcPercent()) * this.reverseDuration);
		}
		this.direction = newDirection;
	}

	public Direction getDirection() {
		return this.direction;
	}

	public void setDirection(Direction direction) {
		this.changeDirection(direction);
	}

	public void setDuration(int duration, int reverseDuration) {
		this.duration = Math.max(1, duration);
		this.reverseDuration = Math.max(1, reverseDuration);
	}

	public float calcPercent() {
		long now = System.currentTimeMillis();
		if (this.direction == Direction.BACKWARDS) {
			return Math.max(0.0F, 1.0F - Math.min(1.0F, (now - this.reverseStartTime) / (float) this.reverseDuration));
		}
		return Math.min(1.0F, (now - this.startTime) / (float) this.duration);
	}

	/** Update start time so the current progress becomes {@code progress}. */
	public void updateStartTime(float progress) {
		long now = System.currentTimeMillis();
		if (this.direction == Direction.FORWARDS) {
			this.startTime = now - (long) (progress * this.duration);
		} else {
			this.reverseStartTime = now - (long) ((1.0F - progress) * this.reverseDuration);
		}
	}

	/** Jump to a settled state (1 for fully forwards, 0 for fully backwards). */
	public void snap(float progress) {
		long now = System.currentTimeMillis();
		this.updateStartTime(progress);
	}

	public void snapToState(float forwardProgress) {
		long now = System.currentTimeMillis();
		if (this.direction == Direction.FORWARDS) {
			this.startTime = now - (long) (forwardProgress * this.duration) - 1L;
		} else {
			this.reverseStartTime = now - (long) ((1.0F - forwardProgress) * this.reverseDuration) - 1L;
		}
	}

	public boolean atStart(float epsilon) {
		return this.calcPercent() <= epsilon;
	}

	public boolean atEnd(float epsilon) {
		return this.calcPercent() >= 1.0F - epsilon;
	}
}
