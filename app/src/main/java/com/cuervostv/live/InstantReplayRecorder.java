package com.cuervostv.live;

import android.media.MediaCodec;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import com.pedro.library.util.AndroidMuxerRecordController;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/** Optional, bounded, video-only rolling cache. The existing MP4 recorder remains intact. */
public final class InstantReplayRecorder extends AndroidMuxerRecordController {
  private static final long MAX_BYTES=24L*1024*1024, MAX_US=35_000_000L;
  private final Object lock=new Object();
  private final ArrayDeque<Frame> frames=new ArrayDeque<>();
  private MediaFormat format;
  private boolean enabled;
  private long bytes;
  private static final class Frame {
    final byte[] data; final long pts; final int flags;
    Frame(byte[] data,long pts,int flags){this.data=data;this.pts=pts;this.flags=flags;}
    boolean key(){return (flags&MediaCodec.BUFFER_FLAG_KEY_FRAME)!=0;}
  }
  public static final class Clip {
    private final MediaFormat format;
    private final List<Frame> frames;
    public final long durationUs;
    private Clip(MediaFormat format,List<Frame> frames){this.format=format;this.frames=frames;durationUs=frames.get(frames.size()-1).pts-frames.get(0).pts;}
    public void write(File file) throws IOException {
      MediaMuxer muxer=null;boolean started=false,ok=false;
      try {
        muxer=new MediaMuxer(file.getAbsolutePath(),MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
        int track=muxer.addTrack(format);muxer.start();started=true;
        long first=frames.get(0).pts;long last=-1;
        for(Frame frame:frames){
          long pts=Math.max(last+1,frame.pts-first);last=pts;
          MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();info.set(0,frame.data.length,pts,frame.flags&MediaCodec.BUFFER_FLAG_KEY_FRAME);
          muxer.writeSampleData(track,ByteBuffer.wrap(frame.data),info);
        }
        muxer.stop();started=false;ok=true;
      } finally {
        if(muxer!=null){if(started)try{muxer.stop();}catch(Exception ignored){}try{muxer.release();}catch(Exception ignored){}}
        if(!ok)file.delete();
      }
    }
  }
  public boolean setCapture(boolean enabled){
    synchronized(lock){if(this.enabled==enabled)return false;this.enabled=enabled;clearLocked();return true;}
  }
  private void clearLocked(){frames.clear();bytes=0;}
  @Override public synchronized void setVideoFormat(MediaFormat f){super.setVideoFormat(f);synchronized(lock){format=f;clearLocked();}}
  @Override public synchronized void resetFormats(){super.resetFormats();synchronized(lock){format=null;clearLocked();}}
  @Override public synchronized void recordVideo(ByteBuffer buffer,MediaCodec.BufferInfo info){
    // Copy the encoder output before the codec releases it; never modify its buffer or BufferInfo.
    synchronized(lock){
      if(enabled&&format!=null&&info.size>0&&(info.flags&(MediaCodec.BUFFER_FLAG_CODEC_CONFIG|MediaCodec.BUFFER_FLAG_END_OF_STREAM))==0){
        try{
          boolean key=(info.flags&MediaCodec.BUFFER_FLAG_KEY_FRAME)!=0;
          if(!frames.isEmpty()&&info.presentationTimeUs<frames.peekLast().pts)clearLocked();
          if(info.size>MAX_BYTES){clearLocked();}
          else if(!frames.isEmpty()||key){
            ByteBuffer view=buffer.duplicate();view.position(info.offset);view.limit(info.offset+info.size);
            byte[] data=new byte[info.size];view.get(data);
            frames.addLast(new Frame(data,info.presentationTimeUs,info.flags));bytes+=data.length;
            while(!frames.isEmpty()&&(bytes>MAX_BYTES||frames.peekLast().pts-frames.peekFirst().pts>MAX_US)){
              bytes-=frames.removeFirst().data.length;
              while(!frames.isEmpty()&&!frames.peekFirst().key())bytes-=frames.removeFirst().data.length;
            }
          }
        }catch(RuntimeException ignored){clearLocked();}
      }
    }
    super.recordVideo(buffer,info);
  }
  @Override public synchronized void recordAudio(ByteBuffer buffer,MediaCodec.BufferInfo info){super.recordAudio(buffer,info);}
  @Override public synchronized void setAudioFormat(MediaFormat format){super.setAudioFormat(format);}
  @Override public synchronized void startRecord(String path,Listener listener,RecordTracks tracks) throws IOException {setCapture(false);super.startRecord(path,listener,tracks);}
  @Override public synchronized void startRecord(java.io.FileDescriptor fd,Listener listener,RecordTracks tracks) throws IOException {setCapture(false);super.startRecord(fd,listener,tracks);}
  @Override public synchronized void stopRecord(){super.stopRecord();}
  public int availableSeconds(){synchronized(lock){return frames.size()<2?0:(int)((frames.peekLast().pts-frames.peekFirst().pts)/1_000_000L);}}
  public Clip take(int seconds){
    synchronized(lock){
      if(seconds<1||seconds>30||!enabled||format==null||frames.size()<2||availableSeconds()<seconds-1)return null;
      long target=frames.peekLast().pts-seconds*1_000_000L;
      List<Frame> all=new ArrayList<>(frames);int start=0;
      for(int i=0;i<all.size();i++){Frame f=all.get(i);if(f.pts>target)break;if(f.key())start=i;}
      List<Frame> selected=new ArrayList<>(all.subList(start,all.size()));
      if(selected.size()<2||!selected.get(0).key())return null;
      Clip clip=new Clip(format,selected);enabled=false;clearLocked();return clip;
    }
  }
}
