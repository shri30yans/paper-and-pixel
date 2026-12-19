package com.photonotes;
import java.util.ArrayList;
public class MarkupSessionTest {
 public static void main(String[] args) {
  ArrayList<InkCodec.Stroke> before = new ArrayList<>();
  InkCodec.Stroke original = new InkCodec.Stroke(0xFF111111, 0.012f, InkCodec.PEN);
  original.points.add(0.1f); original.points.add(0.1f); original.points.add(0.2f); original.points.add(0.2f);
  before.add(original);
  String snapshot = MarkupSession.snapshot(InkCodec.encode(before));
  ArrayList<InkCodec.Stroke> during = InkCodec.decode(snapshot);
  InkCodec.Stroke added = new InkCodec.Stroke(0x66FDD835, 0.038f, InkCodec.HIGHLIGHTER);
  added.points.add(0.3f); added.points.add(0.3f); added.points.add(0.5f); added.points.add(0.5f);
  during.add(added);
  String current = InkCodec.encode(during);
  if (!MarkupSession.changed(snapshot, current)) throw new AssertionError("session should detect markup changes");
  String cancelled = MarkupSession.cancel(snapshot);
  ArrayList<InkCodec.Stroke> restored = InkCodec.decode(cancelled);
  if (restored.size() != 1 || restored.get(0).color != 0xFF111111) throw new AssertionError("cancel rollback");
  String committed = MarkupSession.done(current);
  ArrayList<InkCodec.Stroke> kept = InkCodec.decode(committed);
  if (kept.size() != 2) throw new AssertionError("done commit");
  if (!InkCodec.HIGHLIGHTER.equals(kept.get(1).style) || InkCodec.opacityOf(kept.get(1).color) != 0x66) throw new AssertionError("style alpha persist");
  InkCodec.Stroke pencil = new InkCodec.Stroke(0xD2111111, 0.009f, InkCodec.PENCIL);
  pencil.points.add(0.2f); pencil.points.add(0.2f); pencil.points.add(0.25f); pencil.points.add(0.28f);
  InkCodec.Stroke marker = new InkCodec.Stroke(0xFF1E88E5, 0.022f, InkCodec.MARKER);
  marker.points.add(0.4f); marker.points.add(0.4f); marker.points.add(0.5f); marker.points.add(0.42f);
  ArrayList<InkCodec.Stroke> styled = new ArrayList<>();
  styled.add(pencil); styled.add(marker);
  ArrayList<InkCodec.Stroke> decoded = InkCodec.decode(InkCodec.encode(styled));
  if (!InkCodec.PENCIL.equals(decoded.get(0).style) || InkCodec.opacityOf(decoded.get(0).color) != 0xD2) throw new AssertionError("pencil persist");
  if (!InkCodec.MARKER.equals(decoded.get(1).style) || !decoded.get(1).flatCap()) throw new AssertionError("fountain persist");
  System.out.println("Markup session checks passed");
 }
}
