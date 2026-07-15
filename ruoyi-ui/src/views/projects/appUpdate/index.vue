<template>
  <div class="app-container">
    <el-tabs v-model="activeTab" @tab-click="handleTab">
      <el-tab-pane label="软件版本" name="versions">
        <el-form ref="queryForm" :model="queryParams" size="small" :inline="true">
          <el-form-item label="版本名称" prop="versionName">
            <query-autocomplete v-model="queryParams.versionName" :fetcher="listAppVersion" query-field="versionName" label-field="versionName" placeholder="请输入版本名称" @enter="getVersions" />
          </el-form-item>
          <el-form-item label="发布状态" prop="publishStatus">
            <el-select v-model="queryParams.publishStatus" placeholder="全部" clearable>
              <el-option label="草稿" value="0" />
              <el-option label="已发布" value="1" />
              <el-option label="已停用" value="2" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="el-icon-search" size="mini" @click="getVersions">搜索</el-button>
            <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
          </el-form-item>
        </el-form>

        <el-row :gutter="10" class="mb8">
          <el-col :span="1.5">
            <el-button v-hasPermi="['projects:appUpdate:add']" type="primary" plain icon="el-icon-plus" size="mini" @click="openCreate">新增版本</el-button>
          </el-col>
          <right-toolbar :show-search.sync="showSearch" @queryTable="getVersions" />
        </el-row>

        <el-table v-loading="loading" :data="versions">
          <el-table-column label="版本号" align="center" prop="versionCode" width="90" />
          <el-table-column label="版本名称" align="center" prop="versionName" width="120" />
          <el-table-column label="APK 文件" min-width="190" show-overflow-tooltip>
            <template slot-scope="scope">
              <el-link :href="fileUrl(scope.row.apkUrl)" target="_blank" type="primary">{{ scope.row.apkUrl }}</el-link>
            </template>
          </el-table-column>
          <el-table-column label="SHA-256" prop="sha256" min-width="160" show-overflow-tooltip />
          <el-table-column label="大小" align="center" width="100">
            <template slot-scope="scope">{{ formatSize(scope.row.fileSize) }}</template>
          </el-table-column>
          <el-table-column label="状态" align="center" width="90">
            <template slot-scope="scope">
              <el-tag :type="statusType(scope.row.publishStatus)" size="mini">{{ statusLabel(scope.row.publishStatus) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="创建时间" prop="createTime" align="center" width="160" />
          <el-table-column label="操作" align="center" width="270">
            <template slot-scope="scope">
              <el-button v-hasPermi="['projects:appUpdate:push']" size="mini" type="text" icon="el-icon-position" :disabled="scope.row.publishStatus !== '1'" @click="openDispatch(scope.row)">下发更新</el-button>
              <el-button v-hasPermi="['projects:appUpdate:edit']" size="mini" type="text" icon="el-icon-edit" @click="openEdit(scope.row)">修改</el-button>
              <el-button v-hasPermi="['projects:appUpdate:remove']" size="mini" type="text" icon="el-icon-delete" @click="removeVersion(scope.row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <pagination v-show="versionTotal>0" :total="versionTotal" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getVersions" />
      </el-tab-pane>

      <el-tab-pane label="升级记录" name="tasks">
        <el-table v-loading="taskLoading" :data="tasks">
          <el-table-column label="任务ID" prop="taskId" align="center" width="90" />
          <el-table-column label="终端" min-width="150">
            <template slot-scope="scope">{{ scope.row.terminalName || '-' }} ({{ scope.row.terminalId }})</template>
          </el-table-column>
          <el-table-column label="目标版本" align="center" width="130">
            <template slot-scope="scope">{{ scope.row.targetVersionName }} ({{ scope.row.targetVersionCode }})</template>
          </el-table-column>
          <el-table-column label="状态" align="center" width="120">
            <template slot-scope="scope">
              <el-tag :type="taskStatusType(scope.row.taskStatus)" size="mini">{{ taskStatusLabel(scope.row.taskStatus) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="进度" align="center" width="160">
            <template slot-scope="scope"><el-progress :percentage="scope.row.downloadProgress || 0" /></template>
          </el-table-column>
          <el-table-column label="结果" min-width="230" show-overflow-tooltip>
            <template slot-scope="scope">{{ resultLabel(scope.row.resultMessage) }}</template>
          </el-table-column>
          <el-table-column label="下发时间" prop="commandTime" align="center" width="165" />
          <el-table-column label="完成时间" prop="finishTime" align="center" width="165" />
        </el-table>
        <pagination v-show="taskTotal>0" :total="taskTotal" :page.sync="taskQuery.pageNum" :limit.sync="taskQuery.pageSize" @pagination="getTasks" />
      </el-tab-pane>
    </el-tabs>

    <el-dialog :title="dialogTitle" :visible.sync="editorOpen" width="620px" append-to-body destroy-on-close :close-on-click-modal="false" @close="resetEditor">
      <el-form ref="versionForm" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="版本编号" prop="versionCode">
          <el-input-number v-model="form.versionCode" :min="1" :precision="0" controls-position="right" />
          <span class="help"> 每次发布必须递增</span>
        </el-form-item>
        <el-form-item label="版本名称" prop="versionName">
          <el-input v-model="form.versionName" placeholder="例如 1.2.0" />
        </el-form-item>
        <el-form-item label="APK 文件" prop="apkUrl">
          <el-upload
            ref="apkUpload"
            :headers="headers"
            :action="uploadUrl"
            accept=".apk"
            :limit="1"
            :on-success="uploadSuccess"
            :on-error="uploadError"
            :before-upload="beforeUpload"
            :file-list="fileList"
          >
            <el-button size="small" type="primary">选择 APK</el-button>
            <div slot="tip" class="el-upload__tip">仅允许 APK，最大 200 MB；请使用与现场应用一致的签名证书。</div>
          </el-upload>
          <div v-if="form.apkUrl" class="uploaded-file">{{ form.apkUrl }}</div>
        </el-form-item>
        <el-form-item label="发布状态" prop="publishStatus">
          <el-radio-group v-model="form.publishStatus">
            <el-radio label="0">草稿</el-radio>
            <el-radio label="1">已发布</el-radio>
            <el-radio label="2">停用</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="更新说明" prop="releaseNote">
          <el-input v-model="form.releaseNote" type="textarea" :rows="3" placeholder="本版本更新内容" />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitVersion">确定</el-button>
        <el-button @click="editorOpen = false">取消</el-button>
      </div>
    </el-dialog>

    <el-dialog title="下发软件更新" :visible.sync="dispatchOpen" width="500px" append-to-body>
      <el-form label-width="100px">
        <el-form-item label="目标版本">{{ dispatchVersion.versionName }} ({{ dispatchVersion.versionCode }})</el-form-item>
        <el-form-item label="目标终端">
          <el-select v-model="terminalIds" multiple filterable collapse-tags placeholder="请选择目标终端（可多选）" style="width: 100%">
            <el-option
              v-for="item in terminals"
              :key="item.terminalId"
              :value="item.terminalId"
              :label="item.terminalId + ' - ' + (item.deviceName || '未命名') + ' / 当前 ' + (item.currentAppVersionName || '未上报')"
            />
          </el-select>
          <div class="dispatch-actions">
            <el-button type="text" @click="selectAllTerminals">全选终端</el-button>
            <el-button type="text" @click="terminalIds = []">清空选择</el-button>
            <span>已选择 {{ terminalIds.length }} 台</span>
          </div>
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="dispatch">确认下发</el-button>
        <el-button @click="dispatchOpen = false">取消</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { getToken } from '@/utils/auth'
import { listTerminal } from '@/api/projects/terminal'
import { listAppVersion, getAppVersion, addAppVersion, updateAppVersion, deleteAppVersion, pushAppVersions, listAppUpdateTask } from '@/api/projects/appUpdate'
import QueryAutocomplete from '@/components/QueryAutocomplete'

export default {
  name: 'ProjectsAppUpdate',
  components: { QueryAutocomplete },
  data() {
    return {
      activeTab: 'versions', showSearch: true, loading: false, taskLoading: false,
      versions: [], versionTotal: 0, tasks: [], taskTotal: 0, terminals: [],
      queryParams: { pageNum: 1, pageSize: 10, versionName: null, publishStatus: null },
      taskQuery: { pageNum: 1, pageSize: 10 },
      editorOpen: false, dialogTitle: '', form: {}, fileList: [],
      dispatchOpen: false, dispatchVersion: {}, terminalIds: [],
      uploadUrl: process.env.VUE_APP_BASE_API + '/projects/appUpdate/upload',
      headers: { Authorization: 'Bearer ' + getToken() },
      rules: {
        versionCode: [{ required: true, message: '请输入递增的版本编号', trigger: 'blur' }],
        versionName: [{ required: true, message: '请输入版本名称', trigger: 'blur' }],
        apkUrl: [{ required: true, message: '请上传 APK 文件', trigger: 'change' }]
      }
    }
  },
  created() { this.refreshPage() },
  activated() { this.refreshPage() },
  methods: {
    listAppVersion,
    refreshPage() {
      if (this.activeTab === 'tasks') {
        this.getTasks()
      } else {
        this.getVersions()
      }
      this.loadTerminals()
    },
    getVersions() {
      this.loading = true
      listAppVersion(this.queryParams).then(res => { this.versions = res.rows || []; this.versionTotal = res.total || 0; this.loading = false })
    },
    getTasks() {
      this.taskLoading = true
      listAppUpdateTask(this.taskQuery).then(res => { this.tasks = res.rows || []; this.taskTotal = res.total || 0; this.taskLoading = false })
    },
    loadTerminals() {
      listTerminal({ pageNum: 1, pageSize: 1000 }).then(res => { this.terminals = res.rows || [] })
    },
    handleTab(tab) { if (tab.name === 'tasks') this.getTasks() },
    resetQuery() { this.resetForm('queryForm'); this.getVersions() },
    emptyForm() {
      this.form = { versionId: null, appName: 'Electronic Doorplate', packageName: 'com.test', versionCode: 1, versionName: '', apkUrl: '', apkPath: '', fileSize: null, sha256: '', publishStatus: '0', releaseNote: '' }
      this.fileList = []
    },
    resetEditor() {
      this.emptyForm()
      this.$nextTick(() => {
        if (this.$refs.versionForm) {
          this.$refs.versionForm.clearValidate()
        }
      })
    },
    openCreate() { this.emptyForm(); this.dialogTitle = '新增软件版本'; this.editorOpen = true },
    openEdit(row) {
      getAppVersion(row.versionId).then(res => { this.form = res.data; this.fileList = []; this.dialogTitle = '修改软件版本'; this.editorOpen = true })
    },
    beforeUpload(file) {
      const ok = /\.apk$/i.test(file.name) && file.size <= 200 * 1024 * 1024
      if (!ok) this.$modal.msgError('仅允许上传不超过 200 MB 的 APK 文件')
      return ok
    },
    uploadSuccess(res) {
      if (res.code !== 200) { this.$modal.msgError(res.msg || '上传失败'); return }
      Object.assign(this.form, { apkUrl: res.apkUrl, apkPath: res.apkPath, fileSize: res.fileSize, sha256: res.sha256 })
      this.$modal.msgSuccess('APK 上传成功')
      this.$refs.versionForm && this.$refs.versionForm.validateField('apkUrl')
    },
    uploadError() { this.$modal.msgError('APK 上传失败') },
    submitVersion() {
      this.$refs.versionForm.validate(valid => {
        if (!valid) return
        const submit = this.form.versionId ? updateAppVersion(this.form) : addAppVersion(this.form)
        submit.then(() => { this.$modal.msgSuccess('保存成功'); this.editorOpen = false; this.getVersions() })
      })
    },
    removeVersion(row) {
      this.$modal.confirm('确认删除软件版本 ' + row.versionName + ' 吗？').then(() => deleteAppVersion(row.versionId)).then(() => { this.$modal.msgSuccess('删除成功'); this.getVersions() }).catch(() => {})
    },
    openDispatch(row) { this.dispatchVersion = row; this.terminalIds = []; this.loadTerminals(); this.dispatchOpen = true },
    selectAllTerminals() { this.terminalIds = this.terminals.map(item => item.terminalId) },
    dispatch() {
      if (!this.terminalIds.length) { this.$modal.msgError('请选择至少一台目标终端'); return }
      pushAppVersions(this.dispatchVersion.versionId, this.terminalIds).then(res => {
        if (res.failedCount > 0) {
          const failed = (res.dispatchResults || []).filter(item => !item.success).map(item => item.terminalId + '：' + item.message).join('；')
          this.$modal.msgWarning((res.msg || '批量下发完成') + (failed ? '。' + failed : ''))
        } else {
          this.$modal.msgSuccess(res.msg || '批量下发完成')
        }
        this.dispatchOpen = false; this.activeTab = 'tasks'; this.getTasks()
      })
    },
    fileUrl(url) { return (process.env.VUE_APP_BASE_API || '') + (url || '') },
    formatSize(size) { return size ? (size / 1024 / 1024).toFixed(2) + ' MB' : '-' },
    statusLabel(s) { return { '0': '草稿', '1': '已发布', '2': '已停用' }[s] || '-' },
    statusType(s) { return s === '1' ? 'success' : (s === '2' ? 'info' : 'warning') },
    taskStatusLabel(s) {
      return {
        CREATED: '已创建',
        PUSHED: '已下发',
        OFFLINE: '终端离线',
        DOWNLOADING: '下载中',
        VERIFYING: '校验中',
        INSTALLING: '安装中',
        SUCCESS: '升级成功',
        FAILED: '升级失败'
      }[s] || s || '-'
    },
    taskStatusType(s) {
      if (s === 'SUCCESS') return 'success'
      if (s === 'FAILED' || s === 'OFFLINE') return 'danger'
      if (s === 'INSTALLING' || s === 'DOWNLOADING' || s === 'VERIFYING') return 'warning'
      return 'info'
    },
    resultLabel(message) {
      const map = {
        'Terminal is offline': '终端离线，升级命令未下发',
        'Command sent': '升级命令已下发',
        'APK package or version does not match command': 'APK 包名或版本编号与下发任务不一致',
        'Invalid or obsolete update command': '升级命令无效或目标版本不高于当前版本',
        'Another update is already running': '设备正在执行另一项升级任务',
        'APK size verification failed': 'APK 文件大小校验失败',
        'APK SHA-256 verification failed': 'APK SHA-256 校验失败',
        'Installed version reported by terminal': '终端已上报安装后的软件版本'
      }
      return map[message] || message || '-'
    }
  }
}
</script>

<style scoped>
.help { margin-left: 8px; color: #909399; }
.uploaded-file { margin-top: 6px; color: #606266; word-break: break-all; }
.dispatch-actions { color: #909399; font-size: 12px; margin-top: 5px; }
</style>
