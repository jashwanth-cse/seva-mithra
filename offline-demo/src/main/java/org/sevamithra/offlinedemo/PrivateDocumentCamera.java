package org.sevamithra.offlinedemo;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.ImageFormat;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.media.Image;
import android.media.ImageReader;
import android.os.Handler;
import android.os.HandlerThread;
import android.util.Size;
import android.view.Surface;
import android.view.TextureView;
import java.nio.ByteBuffer;
import java.util.Arrays;

/** In-app camera. JPEG bytes are returned in memory; no camera intent or public file is used. */
final class PrivateDocumentCamera {
  interface Callback { void captured(byte[] jpeg); void failed(String reason); }
  private final Activity activity;
  private final Callback callback;
  private HandlerThread thread;
  private Handler handler;
  private CameraDevice camera;
  private CameraCaptureSession session;
  private ImageReader reader;
  private Surface previewSurface;
  private TextureView texture;
  private int sensorOrientation;
  private volatile boolean active;

  PrivateDocumentCamera(Activity activity,Callback callback){this.activity=activity;this.callback=callback;}
  void start(TextureView view){
    stop();texture=view;active=true;thread=new HandlerThread("private-document-camera");thread.start();handler=new Handler(thread.getLooper());
    if(view.isAvailable())open();
    else view.setSurfaceTextureListener(new TextureView.SurfaceTextureListener(){
      public void onSurfaceTextureAvailable(SurfaceTexture s,int w,int h){open();}
      public void onSurfaceTextureSizeChanged(SurfaceTexture s,int w,int h){}
      public boolean onSurfaceTextureDestroyed(SurfaceTexture s){stop();return true;}
      public void onSurfaceTextureUpdated(SurfaceTexture s){}
    });
  }
  private void open(){
    if(!active||texture==null||!texture.isAvailable())return;
    if(activity.checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){callback.failed("camera_permission");return;}
    try{
      CameraManager manager=(CameraManager)activity.getSystemService(Activity.CAMERA_SERVICE);
      String id=null;CameraCharacteristics selected=null;
      for(String candidate:manager.getCameraIdList()){
        CameraCharacteristics c=manager.getCameraCharacteristics(candidate);
        if(Integer.valueOf(CameraCharacteristics.LENS_FACING_BACK).equals(c.get(CameraCharacteristics.LENS_FACING))){id=candidate;selected=c;break;}
      }
      if(id==null||selected==null){callback.failed("no_back_camera");return;}
      sensorOrientation=selected.get(CameraCharacteristics.SENSOR_ORIENTATION)==null?90:selected.get(CameraCharacteristics.SENSOR_ORIENTATION);
      StreamConfigurationMap sizes=selected.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
      if(sizes==null){callback.failed("camera_sizes");return;}
      Size jpeg=chooseSize(sizes.getOutputSizes(ImageFormat.JPEG),2400);
      Size preview=chooseSize(sizes.getOutputSizes(SurfaceTexture.class),1600);
      reader=ImageReader.newInstance(jpeg.getWidth(),jpeg.getHeight(),ImageFormat.JPEG,2);
      reader.setOnImageAvailableListener(r->{
        try(Image image=r.acquireLatestImage()){
          if(image==null||!active)return;
          ByteBuffer buffer=image.getPlanes()[0].getBuffer();if(buffer.remaining()>16*1024*1024){callback.failed("capture_too_large");return;}byte[] bytes=new byte[buffer.remaining()];buffer.get(bytes);
          if(active)callback.captured(bytes);else Arrays.fill(bytes,(byte)0);
        }catch(Exception e){if(active)callback.failed("capture_read");}
      },handler);
      texture.getSurfaceTexture().setDefaultBufferSize(preview.getWidth(),preview.getHeight());
      previewSurface=new Surface(texture.getSurfaceTexture());
      manager.openCamera(id,new CameraDevice.StateCallback(){
        public void onOpened(CameraDevice device){if(!active){device.close();return;}camera=device;createPreview();}
        public void onDisconnected(CameraDevice device){device.close();camera=null;if(active)callback.failed("camera_disconnected");}
        public void onError(CameraDevice device,int error){device.close();camera=null;if(active)callback.failed("camera_error");}
      },handler);
    }catch(Exception e){callback.failed("camera_open");}
  }
  private static Size chooseSize(Size[] choices,int longestLimit){
    if(choices==null||choices.length==0)throw new IllegalArgumentException("No output size");
    Size best=null,smallest=choices[0];for(Size size:choices){int longest=Math.max(size.getWidth(),size.getHeight());
      if(size.getWidth()*size.getHeight()<smallest.getWidth()*smallest.getHeight())smallest=size;
      if(longest>longestLimit)continue;
      if(best==null||size.getWidth()*size.getHeight()>best.getWidth()*best.getHeight())best=size;
    }
    return best==null?smallest:best;
  }
  private void createPreview(){
    if(!active||camera==null||reader==null||previewSurface==null)return;
    try{
      camera.createCaptureSession(Arrays.asList(previewSurface,reader.getSurface()),new CameraCaptureSession.StateCallback(){
        public void onConfigured(CameraCaptureSession value){
          if(!active){value.close();return;}session=value;
          try{CaptureRequest.Builder request=camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);request.addTarget(previewSurface);request.set(CaptureRequest.CONTROL_AF_MODE,CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);session.setRepeatingRequest(request.build(),null,handler);}
          catch(Exception e){callback.failed("preview_start");}
        }
        public void onConfigureFailed(CameraCaptureSession value){if(active)callback.failed("preview_configure");}
      },handler);
    }catch(Exception e){callback.failed("preview_create");}
  }
  void takePhoto(){
    if(!active||camera==null||session==null||reader==null){callback.failed("camera_not_ready");return;}
    try{CaptureRequest.Builder request=camera.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE);
      request.addTarget(reader.getSurface());request.set(CaptureRequest.CONTROL_AF_MODE,CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
      int rotation=activity.getWindowManager().getDefaultDisplay().getRotation();
      int degrees=rotation==Surface.ROTATION_90?90:rotation==Surface.ROTATION_180?180:rotation==Surface.ROTATION_270?270:0;
      request.set(CaptureRequest.JPEG_ORIENTATION,(sensorOrientation-degrees+360)%360);
      session.capture(request.build(),null,handler);
    }catch(Exception e){callback.failed("camera_capture");}
  }
  void stop(){
    active=false;
    if(session!=null){session.close();session=null;}
    if(camera!=null){camera.close();camera=null;}
    if(reader!=null){reader.close();reader=null;}
    if(previewSurface!=null){previewSurface.release();previewSurface=null;}
    if(thread!=null){thread.quitSafely();thread=null;handler=null;}
    if(texture!=null){texture.setSurfaceTextureListener(null);texture=null;}
  }
}
