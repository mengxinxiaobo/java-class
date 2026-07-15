<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="设备编号" prop="terminalId">
        <query-autocomplete v-model="queryParams.terminalId" :fetcher="listTerminal" query-field="terminalId" label-field="terminalId" :extra-fields="['deviceName']" placeholder="请输入设备编号" @enter="handleQuery" />
      </el-form-item>
      <el-form-item label="设备名称" prop="deviceName">
        <query-autocomplete v-model="queryParams.deviceName" :fetcher="listTerminal" query-field="deviceName" label-field="deviceName" :extra-fields="['terminalId']" placeholder="请输入设备名称" @enter="handleQuery" />
      </el-form-item>
      <el-form-item label="在线状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="请选择状态" clearable style="width: 120px">
          <el-option label="在线" value="0" />
          <el-option label="离线" value="1" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="el-icon-video-play" size="mini" :disabled="multiple" @click="openMediaLock" v-hasPermi="['projects:terminalDisplay:edit']">切换展示模式</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="warning" plain icon="el-icon-monitor" size="mini" :disabled="multiple" @click="switchNormal" v-hasPermi="['projects:terminalDisplay:edit']">恢复正常班牌</el-button>
      </el-col>
      <el-col :span="1.5" class="selection-tip">
        已选择 {{ ids.length }} 台设备
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList" />
    </el-row>

    <el-table v-loading="loading" :data="terminalList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="设备编号" prop="terminalId" width="100" align="center" />
      <el-table-column label="设备名称" prop="deviceName" min-width="160" />
      <el-table-column label="教室" prop="roomName" min-width="140" />
      <el-table-column label="在线状态" width="100" align="center">
        <template slot-scope="scope"><el-tag :type="scope.row.status === '0' ? 'success' : 'info'" size="mini">{{ scope.row.status === '0' ? '在线' : '离线' }}</el-tag></template>
      </el-table-column>
      <el-table-column label="当前模式" width="130" align="center">
        <template slot-scope="scope">{{ modeText(stateOf(scope.row.terminalId).displayMode) }}</template>
      </el-table-column>
      <el-table-column label="播放清单" min-width="160">
        <template slot-scope="scope">{{ stateOf(scope.row.terminalId).playlistName || '-' }}</template>
      </el-table-column>
      <el-table-column label="更新时间" width="160">
        <template slot-scope="scope">{{ stateOf(scope.row.terminalId).updateTime || '-' }}</template>
      </el-table-column>
    </el-table>
    <pagination v-show="total>0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList" />

    <el-dialog title="切换到展示模式" :visible.sync="open" width="560px" append-to-body>
      <el-alert :title="'将同时控制已选择的 ' + ids.length + ' 台设备'" type="info" show-icon :closable="false" style="margin-bottom: 18px" />
      <el-form ref="form" :model="form" label-width="110px">
        <el-form-item label="播放清单" required>
          <el-select v-model="form.playlistId" filterable placeholder="请选择播放清单" style="width: 100%">
            <el-option v-for="p in playlistOptions" :key="p.playlistId" :label="p.playlistId + ' - ' + p.playlistName" :value="p.playlistId" />
          </el-select>
        </el-form-item>
        <el-form-item label="锁定触摸"><el-switch v-model="form.lockTouch" active-text="锁定" inactive-text="不锁定" /></el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer"><el-button type="primary" @click="switchMediaLock">确定</el-button><el-button @click="open=false">取消</el-button></div>
    </el-dialog>
  </div>
</template>

<script>
import { listTerminal } from '@/api/projects/terminal'
import { listTerminalDisplay, switchTerminalDisplay } from '@/api/projects/terminalDisplay'
import { listDisplayPlaylist } from '@/api/projects/displayPlaylist'
import QueryAutocomplete from '@/components/QueryAutocomplete'

export default {
  name: 'TerminalDisplay',
  components: { QueryAutocomplete },
  data() {
    return {
      loading: false,
      terminalList: [],
      stateMap: {},
      playlistOptions: [],
      ids: [],
      multiple: true,
      total: 0,
      open: false,
      showSearch: true,
      queryParams: { pageNum: 1, pageSize: 10, terminalId: null, deviceName: null, status: null },
      form: { playlistId: null, lockTouch: true }
    }
  },
  created() { this.refreshPage() },
  activated() { this.refreshPage() },
  methods: {
    listTerminal,
    refreshPage() {
      this.getList()
      this.loadPlaylists()
    },
    getList() {
      this.loading = true
      listTerminal(this.queryParams).then(r => {
        this.terminalList = r.rows || []
        this.total = r.total
        this.loading = false
        return listTerminalDisplay({ pageNum: 1, pageSize: 1000 })
      }).then(r => {
        const map = {}
        ;(r.rows || []).forEach(i => { map[i.terminalId] = i })
        this.stateMap = map
      })
    },
    loadPlaylists() { listDisplayPlaylist({ pageNum: 1, pageSize: 1000, status: '0' }).then(r => { this.playlistOptions = r.rows || [] }) },
    stateOf(id) { return this.stateMap[id] || {} },
    modeText(mode) { return mode === 'MEDIA_LOCK' ? '展示模式' : '正常班牌' },
    handleQuery() { this.queryParams.pageNum = 1; this.getList() },
    resetQuery() { this.resetForm('queryForm'); this.handleQuery() },
    handleSelectionChange(s) { this.ids = s.map(i => i.terminalId); this.multiple = !s.length },
    openMediaLock() { this.form = { playlistId: null, lockTouch: true }; this.loadPlaylists(); this.open = true },
    switchMediaLock() {
      if (!this.form.playlistId) { this.$modal.msgError('请选择播放清单'); return }
      this.sendMode({ terminalIds: this.ids, displayMode: 'MEDIA_LOCK', playlistId: this.form.playlistId, lockTouch: this.form.lockTouch })
    },
    switchNormal() {
      this.$modal.confirm('确认将已选择的 ' + this.ids.length + ' 台设备恢复为正常班牌模式？').then(() => {
        this.sendMode({ terminalIds: this.ids, displayMode: 'NORMAL', lockTouch: false })
      }).catch(() => {})
    },
    sendMode(data) {
      switchTerminalDisplay(data).then(r => {
        const d = r.data || {}
        this.$modal.msgSuccess('保存成功，已推送设备数：' + (d.pushedCount || 0))
        this.open = false
        this.getList()
      })
    }
  }
}
</script>

<style scoped>
.selection-tip {
  height: 28px;
  line-height: 28px;
  color: #606266;
  font-size: 13px;
}
</style>
