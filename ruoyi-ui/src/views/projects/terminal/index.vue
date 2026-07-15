<template>
  <div class="app-container">
    <el-form v-show="showSearch" ref="queryForm" :model="queryParams" size="small" :inline="true" label-width="68px">
      <el-form-item label="终端ID" prop="terminalId">
        <query-autocomplete
          v-model="queryParams.terminalId"
          :fetcher="listTerminal"
          query-field="terminalId"
          label-field="terminalId"
          :extra-fields="['deviceName', 'roomName']"
          placeholder="请输入终端ID"
          @enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="IP地址" prop="ipAddress">
        <query-autocomplete
          v-model="queryParams.ipAddress"
          :fetcher="listTerminal"
          query-field="ipAddress"
          label-field="ipAddress"
          :extra-fields="['terminalId', 'deviceName']"
          placeholder="请输入IP地址"
          @enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="教室名" prop="roomName">
        <query-autocomplete
          v-model="queryParams.roomName"
          :fetcher="listTerminal"
          query-field="roomName"
          label-field="roomName"
          :extra-fields="['terminalId', 'deviceName']"
          placeholder="请输入教室名"
          @enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="请选择状态" clearable>
          <el-option label="已连接" value="0" />
          <el-option label="未连接" value="1" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          v-hasPermi="['system:terminal:add']"
          type="primary"
          plain
          icon="el-icon-plus"
          size="mini"
          @click="handleAdd"
        >新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          v-hasPermi="['system:terminal:edit']"
          type="success"
          plain
          icon="el-icon-edit"
          size="mini"
          :disabled="single"
          @click="handleUpdate"
        >修改</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          v-hasPermi="['system:terminal:remove']"
          type="danger"
          plain
          icon="el-icon-delete"
          size="mini"
          :disabled="multiple"
          @click="handleDelete"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          v-hasPermi="['system:terminal:export']"
          type="warning"
          plain
          icon="el-icon-download"
          size="mini"
          @click="handleExport"
        >导出</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          v-hasPermi="['system:terminal:edit']"
          type="primary"
          plain
          icon="el-icon-refresh"
          size="mini"
          @click="handleSyncOnline"
        >同步在线终端</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          v-hasPermi="['system:terminal:edit']"
          type="warning"
          plain
          icon="el-icon-turn-off"
          size="mini"
          :disabled="multiple"
          @click="handleScreenCommand(false)"
        >熄屏</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          v-hasPermi="['system:terminal:edit']"
          type="success"
          plain
          icon="el-icon-open"
          size="mini"
          :disabled="multiple"
          @click="handleScreenCommand(true)"
        >亮屏</el-button>
      </el-col>
      <right-toolbar :show-search.sync="showSearch" @queryTable="getList" />
    </el-row>

    <el-table v-loading="loading" :data="terminalList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="终端ID" align="center" prop="terminalId" />
      <el-table-column label="终端昵称" align="center" prop="deviceName" />
      <el-table-column label="教室名" align="center" prop="roomName">
        <template slot-scope="scope">
          <span>{{ getTerminalRoomName(scope.row) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="MAC地址" align="center" prop="macAddress" />
      <el-table-column label="IP地址" align="center" prop="ipAddress" />
      <el-table-column label="状态" align="center" prop="status">
        <template slot-scope="scope">
          <el-tag :type="scope.row.status == '0' ? 'success' : 'danger'">
            {{ scope.row.status == '0' ? '已连接' : '未连接' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="屏幕状态" align="center" min-width="130">
        <template slot-scope="scope">
          <el-tag :type="screenStatusType(scope.row)" size="mini">
            {{ screenStatusLabel(scope.row) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="归属地" align="center" prop="deptName" min-width="120">
        <template slot-scope="scope">
          <span>{{ scope.row.deptName || '未归属' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button
            v-hasPermi="['system:terminal:edit']"
            size="mini"
            type="text"
            icon="el-icon-edit"
            @click="handleUpdate(scope.row)"
          >修改</el-button>
          <el-button
            v-hasPermi="['system:terminal:edit']"
            size="mini"
            type="text"
            icon="el-icon-refresh"
            @click="handleSync(scope.row)"
          >同步</el-button>
          <el-button
            v-hasPermi="['system:terminal:edit']"
            size="mini"
            type="text"
            icon="el-icon-location"
            @click="handleDeptUpdate(scope.row)"
          >归属地</el-button>
          <el-button
            v-hasPermi="['system:terminal:remove']"
            size="mini"
            type="text"
            icon="el-icon-delete"
            @click="handleDelete(scope.row)"
          >删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination
      v-show="total>0"
      :total="total"
      :page.sync="queryParams.pageNum"
      :limit.sync="queryParams.pageSize"
      @pagination="getList"
    />

    <!-- 添加或修改终端设备对话框 -->
    <el-dialog :title="title" :visible.sync="open" width="500px" append-to-body destroy-on-close :close-on-click-modal="false" @close="reset">
      <el-form ref="form" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="终端ID" prop="terminalId">
          <el-input v-model="form.terminalId" placeholder="请输入终端ID" />
        </el-form-item>
        <el-form-item label="终端昵称" prop="deviceName">
          <el-input v-model="form.deviceName" placeholder="请输入终端昵称" />
        </el-form-item>
        <el-form-item label="MAC地址" prop="macAddress">
          <el-input v-model="form.macAddress" placeholder="请输入MAC地址" />
        </el-form-item>
        <el-form-item label="IP地址" prop="ipAddress">
          <el-input v-model="form.ipAddress" placeholder="请输入IP地址" />
        </el-form-item>
        <el-form-item label="绑定教室" prop="roomId">
          <el-select v-model="form.roomId" placeholder="请选择绑定教室" clearable filterable style="width: 100%">
            <el-option
              v-for="room in roomList"
              :key="room.roomId"
              :label="room.roomName + ' (' + room.roomCode + ')'"
              :value="room.roomId"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-select v-model="form.status" placeholder="请选择状态" clearable>
            <el-option label="已连接" value="0" />
            <el-option label="未连接" value="1" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" placeholder="请输入备注" />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="cancel">取 消</el-button>
      </div>
    </el-dialog>

    <el-dialog title="修改设备归属地" :visible.sync="deptOpen" width="420px" append-to-body destroy-on-close :close-on-click-modal="false">
      <el-form ref="deptForm" :model="deptForm" :rules="deptRules" label-width="90px">
        <el-form-item label="终端ID">
          <el-input v-model="deptForm.terminalId" disabled />
        </el-form-item>
        <el-form-item label="归属地" prop="deptId">
          <treeselect v-model="deptForm.deptId" :options="deptOptions" placeholder="请选择设备归属地" />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitDeptForm">确 定</el-button>
        <el-button @click="deptOpen = false">取 消</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listTerminal, getTerminal, delTerminal, addTerminal, updateTerminal, syncTerminal, syncOnlineTerminal } from '@/api/projects/terminal'
import { sendTerminalScreenCommand } from '@/api/projects/terminalScreen'
import { listPxClassroom } from '@/api/projects/externalSignage'
import { deptTreeSelect } from '@/api/system/user'
import Treeselect from '@riophae/vue-treeselect'
import '@riophae/vue-treeselect/dist/vue-treeselect.css'
import QueryAutocomplete from '@/components/QueryAutocomplete'

export default {
  name: 'Terminal',
  components: { Treeselect, QueryAutocomplete },
  data() {
    return {
      // 遮罩层
      loading: true,
      // 选中数组
      ids: [],
      // 非单个禁用
      single: true,
      // 非多个禁用
      multiple: true,
      // 显示搜索条件
      showSearch: true,
      // 教室列表
      roomList: [],
      // 总条数
      total: 0,
      // 终端设备表格数据
      terminalList: [],
      // 弹出层标题
      title: '',
      // 是否显示弹出层
      open: false,
      deptOpen: false,
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        terminalId: null,
        deviceName: null,
        macAddress: null,
        ipAddress: null,
        roomId: null,
        roomName: null,
        status: null
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
        terminalId: [
          { required: true, message: '终端ID不能为空', trigger: 'blur' }
        ]
      },
      deptForm: {
        terminalId: null,
        oldTerminalId: null,
        deptId: null
      },
      deptOptions: [],
      deptRules: {
        deptId: [
          { required: true, message: '归属地不能为空', trigger: 'change' }
        ]
      }
    }
  },
  computed: {
    roomNameMap() {
      return this.roomList.reduce((map, room) => {
        map[String(room.roomId)] = room.roomName
        return map
      }, {})
    }
  },
  created() {
    this.refreshPage()
  },
  activated() {
    this.refreshPage()
  },
  methods: {
    listTerminal,
    refreshPage() {
      this.getRoomList()
      this.getDeptTree()
      this.getList()
    },
    /** 获取教室列表 */
    getRoomList() {
      listPxClassroom().then(response => {
        this.roomList = response.data || []
      })
    },
    getDeptTree() {
      deptTreeSelect().then(response => {
        this.deptOptions = response.data || []
      })
    },

    /** 查询终端设备列表 */
    getList() {
      this.loading = true
      listTerminal(this.queryParams).then(response => {
        this.terminalList = response.rows
        this.total = response.total
        this.loading = false
      })
    },
    /** 从终端绑定的 roomId 映射 PX 教室名称 */
    getTerminalRoomName(row) {
      if (row.roomName) {
        return row.roomName
      }
      if (row.roomId != null && this.roomNameMap[String(row.roomId)]) {
        return this.roomNameMap[String(row.roomId)]
      }
      return '-'
    },
    // 取消按钮
    cancel() {
      this.open = false
      this.reset()
    },
    // 表单重置
    reset() {
      this.form = {
        terminalId: null,
        oldTerminalId: null,
        deviceName: null,
        macAddress: null,
        ipAddress: null,
        roomId: null,
        status: null,
        createTime: null,
        remark: null
      }
      this.resetForm('form')
    },
    /** 搜索按钮操作 */
    handleQuery() {
      this.queryParams.pageNum = 1
      this.getList()
    },
    /** 重置按钮操作 */
    resetQuery() {
      this.resetForm('queryForm')
      this.handleQuery()
    },
    // 多选框选中数据
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.terminalId)
      this.single = selection.length !== 1
      this.multiple = !selection.length
    },
    /** 新增按钮操作 */
    handleAdd() {
      this.reset()
      this.open = true
      this.title = '添加终端设备'
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset()
      const terminalId = row.terminalId || this.ids
      getTerminal(terminalId).then(response => {
        this.form = response.data
        this.form.oldTerminalId = response.data.terminalId
        this.open = true
        this.title = '修改终端设备'
      })
    },
    /** 提交按钮 */
    submitForm() {
      this.$refs['form'].validate(valid => {
        if (valid) {
          if (this.form.terminalId != null) {
            updateTerminal(this.form).then(response => {
              this.$modal.msgSuccess(response.msg || '修改成功，已尝试同步终端')
              this.open = false
              this.getList()
            })
          } else {
            addTerminal(this.form).then(response => {
              this.$modal.msgSuccess('新增成功')
              this.open = false
              this.getList()
            })
          }
        }
      })
    },
    /** 同步单个终端 */
    handleSync(row) {
      syncTerminal(row.terminalId).then(response => {
        this.$modal.msgSuccess(response.msg || '同步请求已发送')
      })
    },
    handleDeptUpdate(row) {
      this.deptForm = {
        terminalId: row.terminalId,
        oldTerminalId: row.terminalId,
        deviceName: row.deviceName,
        macAddress: row.macAddress,
        ipAddress: row.ipAddress,
        deptId: row.deptId,
        status: row.status,
        remark: row.remark
      }
      this.deptOpen = true
    },
    submitDeptForm() {
      this.$refs['deptForm'].validate(valid => {
        if (!valid) {
          return
        }
        updateTerminal(this.deptForm).then(response => {
          this.$modal.msgSuccess(response.msg || '归属地修改成功')
          this.deptOpen = false
          this.getList()
        })
      })
    },
    /** 同步所有在线终端 */
    handleSyncOnline() {
      syncOnlineTerminal().then(response => {
        const pushedCount = response.pushedCount == null ? 0 : response.pushedCount
        const onlineCount = response.onlineCount == null ? 0 : response.onlineCount
        this.$modal.msgSuccess(`${response.msg || '同步完成'}，在线 ${onlineCount} 台，已推送 ${pushedCount} 台`)
      })
    },
    /** 对选中的在线终端执行主屏熄屏或亮屏 */
    handleScreenCommand(enabled) {
      if (!this.ids.length) {
        this.$modal.msgError('请先选择目标终端')
        return
      }
      const action = enabled ? '亮屏' : '熄屏'
      this.$modal.confirm(`确认向选中的 ${this.ids.length} 台终端下发${action}命令吗？`).then(() => {
        return sendTerminalScreenCommand({ terminalIds: this.ids, screenId: 0, enabled })
      }).then(response => {
        if (response.failedCount > 0) {
          const failed = (response.results || []).filter(item => !item.success)
            .map(item => `${item.terminalId || '-'}：${item.message}`).join('；')
          this.$modal.msgWarning(`${response.msg}${failed ? '。' + failed : ''}`)
        } else {
          this.$modal.msgSuccess(response.msg || `${action}命令已下发`)
        }
        this.getList()
        setTimeout(() => this.getList(), 1000)
      }).catch(() => {})
    },
    screenStatusLabel(row) {
      if (row.screenResultCode != null && row.screenResultCode !== 0) {
        return '控制失败'
      }
      if (row.screenBacklightEnabled === true) {
        return '亮屏'
      }
      if (row.screenBacklightEnabled === false) {
        return '熄屏'
      }
      return '未上报'
    },
    screenStatusType(row) {
      if (row.screenResultCode != null && row.screenResultCode !== 0) {
        return 'danger'
      }
      if (row.screenBacklightEnabled === true) {
        return 'success'
      }
      if (row.screenBacklightEnabled === false) {
        return 'info'
      }
      return 'warning'
    },
    /** 删除按钮操作 */
    handleDelete(row) {
      const terminalIds = row.terminalId || this.ids
      this.$modal.confirm('是否确认删除终端设备编号为"' + terminalIds + '"的数据项？').then(function() {
        return delTerminal(terminalIds)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess('删除成功')
      }).catch(() => {})
    },
    /** 导出按钮操作 */
    handleExport() {
      this.download('system/terminal/export', {
        ...this.queryParams
      }, `terminal_${new Date().getTime()}.xlsx`)
    }
  }
}
</script>
