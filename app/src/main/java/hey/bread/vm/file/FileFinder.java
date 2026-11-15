package hey.bread.vm.file;

import androidx.annotation.NonNull;

import java.util.ArrayList;

import hey.bread.vm.utils.FileUtils;

public class FileFinder {
    public static String quickFindDisk(@NonNull String _foderpath) {
        if (!_foderpath.isEmpty()) {
            int _startRepeat = 0;
            ArrayList<String> _filelist = new ArrayList<>();
            FileUtils.getAListOfAllFilesAndFoldersInADirectory(_foderpath, _filelist);
            if (!_filelist.isEmpty()) {
                for (int _repeat = 0; _repeat < _filelist.size(); _repeat++) {
                    if (_startRepeat < _filelist.size()) {
                        if (FormatManager.isHardDriveFileFormat(_filelist.get(_startRepeat))) {
                            return _filelist.get(_startRepeat);
                        }
                    }
                    _startRepeat++;
                }
            }
        }
        return "";
    }

    public static String quickFindOptical(@NonNull String _foderpath) {
        if (!_foderpath.isEmpty()) {
            int _startRepeat = 0;
            ArrayList<String> _filelist = new ArrayList<>();
            FileUtils.getAListOfAllFilesAndFoldersInADirectory(_foderpath, _filelist);
            if (!_filelist.isEmpty()) {
                for (int _repeat = 0; _repeat < _filelist.size(); _repeat++) {
                    if (_startRepeat < _filelist.size()) {
                        if (FormatManager.isOpticalFileFormat(_filelist.get(_startRepeat))) {
                            return _filelist.get(_startRepeat);
                        }
                    }
                    _startRepeat++;
                }
            }
        }
        return "";
    }
}
