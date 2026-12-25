package com.example.kingview.demo.task;

import com.example.kingview.demo.utils.Utils;
import com.example.kingview.demo.writesnimei.bean.DeviceInfor;
import com.example.kingview.demo.writesnimei.dao.DAOManager;
import java.util.List;

public class SaveKvAndQuectelDeviceTask extends Thread {
    private DeviceInfor deviceInfor;

    private DeviceInfor quectelDevice;

    public SaveKvAndQuectelDeviceTask(DeviceInfor deviceInfor, DeviceInfor quectelDevice) {
        this.deviceInfor = deviceInfor;
        this.quectelDevice = quectelDevice;
        System.out.println("to save sn : " + deviceInfor.getSn());
        Utils.submitThread(this);
    }

    public void run() {
        try {
            List<DeviceInfor> olds = DAOManager.getDeviceInforDAO().queryBySn(this.deviceInfor.getSn());
            if (olds.size() == 0) {
                DAOManager.saveDeviceInfor(this.deviceInfor);
                if (this.quectelDevice.getSn().length() > 3 && this.quectelDevice.getImei().length() > 6 && this.quectelDevice.getImei2().length() > 6)
                    try {
                        DeviceInfor deviceInforKvNew = DAOManager.getDeviceInforDAO().queryBySn(this.deviceInfor.getSn()).get(0);
                        List<DeviceInfor> oldquectels = DAOManager.getDeviceInforDAO().queryBySn(this.quectelDevice.getSn(), this.quectelDevice.getImei());
                        if (oldquectels.size() <= 0)
                            DAOManager.createSnAndJoin(this.quectelDevice, deviceInforKvNew);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
            } else if (((DeviceInfor)olds.get(0)).getStatus() != this.deviceInfor.getStatus()) {
                if (((DeviceInfor)olds.get(0)).getQuectelsn() != this.deviceInfor.getQuectelsn() &&
                        this.quectelDevice.getSn().length() > 3 && this.quectelDevice.getImei().length() > 6 && this.quectelDevice.getImei2().length() > 6)
                    try {
                        DeviceInfor deviceInforKvNew = DAOManager.getDeviceInforDAO().queryBySn(this.deviceInfor.getSn()).get(0);
                        List<DeviceInfor> oldquectels = DAOManager.getDeviceInforDAO().queryBySn(this.quectelDevice.getSn(), this.quectelDevice.getImei());
                        if (oldquectels.size() <= 0)
                            DAOManager.createSnAndJoin(this.quectelDevice, deviceInforKvNew);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
            } else {
                System.out.println(""+ this.deviceInfor.getSn());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
