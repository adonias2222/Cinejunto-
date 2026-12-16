package br.com.cinejunto.app;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.File;
import java.io.FileNotFoundException;

public class ImportProvider extends ContentProvider {
 @Override public boolean onCreate(){return true;}
 private File file(Uri uri) throws FileNotFoundException {
  if(uri==null||uri.getPathSegments().size()!=1)throw new FileNotFoundException();
  String name=uri.getLastPathSegment();
  if(name==null||!name.matches("[a-zA-Z0-9._-]{1,180}")||name.equals(".")||name.equals(".."))throw new FileNotFoundException();
  File f=new File(new File(getContext().getCacheDir(),"imports"),name);
  if(!f.isFile())throw new FileNotFoundException();
  return f;
 }
 @Override public String getType(Uri uri){String n=uri.getLastPathSegment();return n!=null&&n.endsWith(".webm")?"video/webm":"video/mp4";}
 @Override public Cursor query(Uri u,String[] projection,String selection,String[] args,String sort){
  try{File f=file(u);String[] p=projection==null?new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE}:projection;MatrixCursor c=new MatrixCursor(p);Object[] row=new Object[p.length];for(int i=0;i<p.length;i++){if(OpenableColumns.DISPLAY_NAME.equals(p[i]))row[i]=f.getName().replaceFirst("^[a-f0-9-]{36}_","");else if(OpenableColumns.SIZE.equals(p[i]))row[i]=f.length();}c.addRow(row);return c;}catch(FileNotFoundException e){return null;}
 }
 @Override public ParcelFileDescriptor openFile(Uri u,String mode)throws FileNotFoundException {if(!"r".equals(mode))throw new FileNotFoundException();return ParcelFileDescriptor.open(file(u),ParcelFileDescriptor.MODE_READ_ONLY);}
 @Override public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
 @Override public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
 @Override public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
}
