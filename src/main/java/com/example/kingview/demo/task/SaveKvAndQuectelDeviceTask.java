/*
 * KingView GoogleKey Biz Project
 * 版权说明 / Copyright Notice
 * 中文：版权所有，作者保留一切权利。本工程仅供研究与技术交流使用，切勿商用；如需商用，须事先取得作者书面许可。
 * EN: All rights reserved by the author. This project is provided for research and technical exchange only;
 *     any commercial use requires prior written permission from the author.
 */
package com.example.kingview.demo.task;

import com.example.kingview.demo.utils.Utils;
import com.example.kingview.demo.writesnimei.bean.DeviceInfor;
import com.example.kingview.demo.writesnimei.dao.DAOManager;
import java.util.List;

// 中文：Excel 导入的单条任务（线程池执行）：SN 不存在则新增整机记录；已存在且状态变化才补建模组记录与绑定，避免重复入库。
// EN: Per-row import task (run in a pool): inserts the whole-device row when the SN is new, and only creates the module row plus binding when the existing row changed state, so nothing is imported twice.
public class SaveKvAndQuectelDeviceTask extends Thread {
    private DeviceInfor deviceInfor;

    private DeviceInfor quectelDevice;

    public SaveKvAndQuectelDeviceTask(DeviceInfor deviceInfor, DeviceInfor quectelDevice) {
        this.deviceInfor = deviceInfor;
        this.quectelDevice = quectelDevice;
        System.out.println("to save sn : " + deviceInfor.getSn());
        Utils.submitThread(this);
    }

    // 中文：任务体：按 SN 查重 → 决定新增或补建 → 记录异常日志，异常不外抛以免影响其它行。
    // EN: Task body: look up the SN -> insert or augment -> log exceptions instead of rethrowing so other rows keep importing.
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
